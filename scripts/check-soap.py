import sys
from urllib.request import Request, urlopen
from urllib.error import HTTPError
from xml.etree import ElementTree

SOAP = 'http://schemas.xmlsoap.org/soap/envelope/'
BANQUE = 'http://esmt.sn/banque'
ENDPOINT = sys.argv[1] if len(sys.argv) > 1 else 'http://127.0.0.1:18080/ws'

def call(operation, fields, status=200):
    payload = ''.join(f'<b:{k}>{v}</b:{k}>' for k,v in fields.items())
    soap = f'<s:Envelope xmlns:s="{SOAP}" xmlns:b="{BANQUE}"><s:Body><b:{operation}Request>{payload}</b:{operation}Request></s:Body></s:Envelope>'
    req = Request(ENDPOINT, data=soap.encode(), headers={'Content-Type':'text/xml'})
    try:
        response = urlopen(req, timeout=5)
    except HTTPError as error:
        response = error
    data = response.read()
    assert response.code == status, (response.code, data)
    body = ElementTree.fromstring(data).find(f'{{{SOAP}}}Body')[0]
    return {tag.tag.split('}')[-1]: tag.text for tag in body}

with urlopen(f'{ENDPOINT}/banque.wsdl', timeout=5) as wsdl:
    assert len(wsdl.read()) > 1000
source = {'clientId':'C001'}
assert call('getSolde', source)['solde'] == '150000'
assert call('addClient', {'clientId':'C004','nom':'Test','soldeInitial':1200})['statut'] == 'CREE'
transfer = {'reference':'TEST-TRANSFER','source':'C001','destination':'C004','montant':10000}
result = call('addTransfer', transfer)
assert result['statut'] == 'EXECUTE' and result['soldeSource'] == '140000'
assert call('addTransfer', transfer) == result
assert 'faultstring' in call('addTransfer', dict(transfer,montant=500), 500)
assert call('getSolde', {'clientId':'C004'})['solde'] == '11200'
assert call('addPayment', {'reference':'TEST-PAY','clientId':'C004','beneficiaire':'Facture','montant':1200})['statut'] == 'PAYE'
assert call('getSolde', {'clientId':'C004'})['solde'] == '10000'
assert call('getSolde', source)['solde'] == '140000'
print('OK · WSDL, 4 opérations SOAP, idempotence, rejet référence contradictoire')
