import os
from playwright.sync_api import sync_playwright
os.makedirs('captures',exist_ok=True); U='http://localhost:8080'
with sync_playwright() as p:
    b=p.chromium.launch(channel='chrome'); c=b.new_context(viewport={'width':1280,'height':800},locale='fr-FR'); g=c.new_page()
    errs=[]; g.on('pageerror',lambda e:errs.append(str(e))); g.on('response',lambda r: r.status>=400 and errs.append(f'{r.status} {r.url}'))
    n=lambda x,full=False:(g.wait_for_timeout(400),g.screenshot(path=f'captures/{x}.jpg',type='jpeg',quality=72,full_page=full))
    g.goto(U+'/'); n('ssr-accueil')
    for u in ['/admin/stages','/admin/etudiants','/admin/enseignants','/admin/entreprises','/admin/etudiants/nouveau','/admin/stages/nouveau','/encadrant','/etudiant','/etudiant/stages/1','/admin/stages/2']:
        r=g.goto(U+u); print(u,r.status); assert r.status==200,u
    g.goto(U+'/admin/stages/1/modifier'); print('dates',g.input_value('#dateDebut'),g.input_value('#dateFin')); assert g.input_value('#dateDebut')
    g.goto(U+'/admin/etudiants/nouveau'); g.fill('#nom','Ben Salah'); g.fill('#email','adresse-invalide'); g.click('button[type=submit]'); n('ssr-erreurs')
    # scénario SSR : affecter un encadrant au stage 2
    g.goto(U+'/admin/stages/2'); g.select_option('select[name=enseignantId]',index=1); g.click('text=Affecter >> nth=-1'); g.wait_for_selector('.alert-success'); n('ssr-affectation')
    g.goto(U+'/admin/stages'); n('ssr-stages')
    g.goto(U+'/etudiant/stages/1'); n('ssr-etudiant',True)
    g.goto(U+'/encadrant/stages/1'); print('ordre',g.input_value('#etapeOrdre'))
    g.click('a:has-text("Modifier")'); print('reunion',g.input_value('#dateHeure')); assert g.input_value('#dateHeure')
    g.goto(U+'/encadrant/stages/1'); n('ssr-encadrant',True)
    # client CSR
    g.goto(U+'/csr'); g.wait_for_selector('#table-recent-stages tbody th'); n('csr-tableau')
    g.click('[data-view=stages]'); g.locator('#table-stages tr',has_text='interventions').get_by_role('button',name='Suivi').click(); g.evaluate('scrollTo(0,0)'); n('csr-stages')
    g.click('[data-tab=observations]'); g.click('#btn-new-observation'); g.select_option('#field-type','OBSERVATION'); g.fill('#field-contenu','Bonne progression sur la conception.'); g.click('#btn-submit-modal-form'); g.wait_for_selector('#list-observations >> text=Bonne progression')
    g.click('[data-tab=avancements]'); g.click('#btn-new-avancement'); g.fill('#field-pourcentage','55'); g.fill('#field-description','Conception terminée, développement commencé.'); n('csr-formulaire')
    g.click('#btn-submit-modal-form'); g.wait_for_selector('#list-avancements >> text=55 %'); g.evaluate("document.querySelector('#stage-detail-panel').scrollIntoView({block:'end'})"); n('csr-suivi')
    print('ERREURS',errs)
    for u,s in [('/inconnu',404),('/admin/stages/abc',400),('/admin/stages/999',404),('/api/stages/999',404)]:
        r=c.request.get(U+u,headers={'Accept':'text/html' if 'api' not in u else 'application/json'}); print(u,r.status,'Whitelabel' in r.text()); assert r.status==s and 'Whitelabel' not in r.text()
    b.close(); assert not errs
