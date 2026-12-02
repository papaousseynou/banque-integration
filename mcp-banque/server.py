"""Serveur MCP « banque » : expose la plateforme Banque (gateway + n8n) aux agents IA."""
import logging
import os
import re
import sys
import uuid

import httpx
from mcp.server.fastmcp import Context, FastMCP
from mcp.types import ToolAnnotations
from pydantic import BaseModel, Field

# --- Journalisation : TOUJOURS sur stderr (en stdio, stdout est réservé au protocole) ---
logging.basicConfig(stream=sys.stderr, level=logging.INFO,
                    format="%(asctime)s %(levelname)s %(name)s %(message)s")
log = logging.getLogger("mcp-banque")

# --- Configuration par variables d'environnement ---
API_URL = os.getenv("BANQUE_API_URL", "http://localhost:8000/banque")       # gateway
API_KEY = os.getenv("BANQUE_API_KEY", "")                                    # clé de la gateway
N8N_WEBHOOK_URL = os.getenv("N8N_WEBHOOK_URL", "http://localhost:5678/webhook/virement")
N8N_WEBHOOK_KEY = os.getenv("N8N_WEBHOOK_KEY", "")
PLAFOND = int(os.getenv("PLAFOND_VIREMENT", "1000000"))                      # FCFA par virement
ID_RE = re.compile(r"C\d{3,}")

mcp = FastMCP(
    "banque",
    host=os.getenv("MCP_HOST", "127.0.0.1"),
    port=int(os.getenv("MCP_PORT", "8001")),
)


# --- Utilitaires ---
def _check_id(value: str) -> str:
    if not ID_RE.fullmatch(value or ""):
        raise ValueError(f"Identifiant client invalide : {value!r} (attendu : C001, C002…)")
    return value


def _raise_for_error(r: httpx.Response) -> None:
    """Transforme une erreur HTTP en erreur d'outil lisible par l'agent."""
    if r.is_error:
        raise RuntimeError(f"API Banque {r.status_code} : {r.text[:300]}")


def _gateway() -> httpx.AsyncClient:
    return httpx.AsyncClient(base_url=API_URL, headers={"X-API-Key": API_KEY}, timeout=10.0)


class Confirmation(BaseModel):
    confirmer: bool = Field(description="Confirmer ce virement ?")


# --- Outils ---
@mcp.tool(annotations=ToolAnnotations(readOnlyHint=True))
async def consulter_solde(client_id: str) -> str:
    """Retourne le solde du compte d'un client, en FCFA.
    client_id : identifiant au format C001."""
    cid = _check_id(client_id)
    async with _gateway() as http:
        r = await http.get(f"/clients/{cid}/solde")
    _raise_for_error(r)
    log.info("consulter_solde client=%s", cid)
    return r.text


@mcp.tool(annotations=ToolAnnotations(destructiveHint=False, idempotentHint=False))
async def ajouter_client(client_id: str, nom: str, solde_initial: int = 0) -> str:
    """Crée un nouveau client. client_id au format C004, solde_initial en FCFA (>= 0)."""
    cid = _check_id(client_id)
    if solde_initial < 0 or solde_initial > PLAFOND:
        raise ValueError(f"solde_initial doit être entre 0 et {PLAFOND}")
    if not 1 <= len(nom) <= 80 or not all(c.isalpha() or c in " -'" for c in nom):
        raise ValueError("Nom invalide")
    async with _gateway() as http:
        r = await http.post("/clients", json={"clientId": cid, "nom": nom, "soldeInitial": solde_initial})
    _raise_for_error(r)
    log.info("ajouter_client client=%s", cid)
    return r.text


@mcp.tool(annotations=ToolAnnotations(destructiveHint=True, idempotentHint=False))
async def effectuer_virement(source: str, destination: str, montant: int,
                             ctx: Context) -> str:
    """Effectue un virement de `montant` FCFA du client `source` vers `destination`.
    ACTION SENSIBLE : une confirmation explicite de l'utilisateur est obligatoire.
    Le client MCP affiche la demande de confirmation."""
    src, dst = _check_id(source), _check_id(destination)
    if src == dst:
        raise ValueError("Source et destination identiques")
    if montant <= 0 or montant > PLAFOND:
        raise ValueError(f"Montant invalide : doit être entre 1 et {PLAFOND} FCFA")

    # 1) Humain dans la boucle : confirmation explicite (elicitation MCP)
    message = f"Confirmer le virement de {montant:,} FCFA de {src} vers {dst} ?".replace(",", " ")
    try:
        res = await ctx.elicit(message=message, schema=Confirmation)
        accepte = res.action == "accept" and res.data is not None and res.data.confirmer
    except Exception:
        return "Virement annulé : le client MCP doit prendre en charge la confirmation."
    if not accepte:
        log.warning("virement annulé par l'utilisateur %s->%s %s", src, dst, montant)
        return "Virement annulé par l'utilisateur."

    # 2) Exécution. La référence rend l'opération idempotente côté SOAP.
    ref = f"VIR-{uuid.uuid4().hex[:12]}"
    payload = {"reference": ref, "source": src, "destination": dst, "montant": montant}
    async with httpx.AsyncClient(timeout=30.0) as http:
        r = await http.post(N8N_WEBHOOK_URL, json=payload, headers={"X-API-Key": N8N_WEBHOOK_KEY})
    if r.status_code != 422:
        _raise_for_error(r)
    log.info("virement ref=%s statut_http=%s", ref, r.status_code)
    return r.text


# --- Resource ---
@mcp.resource("banque://clients/{client_id}")
async def client_resource(client_id: str) -> str:
    """Informations de compte d'un client (solde)."""
    cid = _check_id(client_id)
    async with _gateway() as http:
        r = await http.get(f"/clients/{cid}/solde")
    _raise_for_error(r)
    return r.text


# --- Prompt ---
@mcp.prompt()
def analyse_de_compte(client_id: str) -> str:
    """Analyse la situation d'un compte."""
    client_id = _check_id(client_id)
    return (
        f"Analyse le compte du client {client_id} : consulte son solde avec l'outil "
        "consulter_solde, résume la situation en deux phrases et signale tout point "
        "d'attention. Ne propose ni n'effectue aucun virement sans demande explicite."
    )


if __name__ == "__main__":
    # stdio en local (Claude Desktop, VS Code, Inspector) ; "streamable-http" pour un déploiement serveur
    mcp.run(transport=os.getenv("MCP_TRANSPORT", "stdio"))
