"""Client MCP de démonstration. Le clavier représente le host, sans modèle externe."""
import asyncio
import json
import os
import sys

from mcp import ClientSession, types
from mcp.client.streamable_http import streamablehttp_client


async def confirmation(context, request):
    print(request.message, flush=True)
    answer = input("Saisis OUI pour confirmer le virement : ").strip().upper()
    return types.ElicitResult(action="accept", content={"confirmer": True}) if answer == "OUI" else types.ElicitResult(action="decline")


async def call(session, tool, arguments):
    result = await session.call_tool(tool, arguments)
    text = "\n".join(item.text for item in result.content if isinstance(item, types.TextContent))
    if result.isError:
        raise RuntimeError(text)
    print(text, flush=True)
    return text


async def main():
    url = os.getenv("MCP_URL", "http://mcp:8001/mcp")
    async with streamablehttp_client(url) as (read, write, _):
        async with ClientSession(read, write, elicitation_callback=confirmation) as session:
            await session.initialize()
            print("Outils MCP :", ", ".join(tool.name for tool in (await session.list_tools()).tools))
            before = json.loads(await call(session, "consulter_solde", {"client_id": "C001"}))["solde"]
            request = {"source": "C001", "destination": "C002", "montant": int(sys.argv[1]) if len(sys.argv) > 1 else 10000}
            outcome = await call(session, "effectuer_virement", request)
            after = json.loads(await call(session, "consulter_solde", {"client_id": "C001"}))["solde"]
            executed = outcome.startswith("{") and json.loads(outcome).get("statut") == "EXECUTE"
            assert after == before - (request["montant"] if executed else 0), (before, after)
            print(f"Solde C001 avant/après : {before:,} / {after:,} FCFA".replace(",", " "))


if __name__ == "__main__":
    asyncio.run(main())
