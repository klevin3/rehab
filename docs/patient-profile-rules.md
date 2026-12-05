# Regole per aggiungere un profilo paziente

Queste regole definiscono quali profili possono essere registrati nel simulatore e quali
vincoli devono rispettare. In questa task vengono definiti i criteri; la struttura estendibile
dei profili verrà introdotta nella task successiva.

## E1-37 — Dati e validità di `HYPERTENSIVE`

`HYPERTENSIVE` è un profilo illustrativo del simulatore, identificato dall'enum
`ClinicalProfileType.HYPERTENSIVE`. I valori descrivono soltanto la telemetria simulata: il
simulatore non misura la pressione arteriosa e non formula diagnosi.

Il profilo richiede tutti i parametri seguenti. I coefficienti devono essere numeri finiti;
gli intervalli indicati sono quelli accettati dalla validazione comune di
`PatientProfileParameters`.

| Parametro | Valore iniziale del profilo | Intervallo/regola valida |
| --- | ---: | --- |
| Frequenza cardiaca a riposo | 76 BPM | 40–220 BPM |
| SpO₂ a riposo | 98,5% | 70–100% |
| Aumento frequenza cardiaca per intensità | 10 BPM | ≥ 0 |
| Adattamento cardiaco durante esercizio | 0,10 | > 0 |
| Adattamento cardiaco durante recupero | 0,045 | > 0 |
| Calo SpO₂ per intensità | 0,10 punti percentuali | ≥ 0 |
| Adattamento SpO₂ durante esercizio | 0,08 | > 0 |
| Adattamento SpO₂ durante recupero | 0,07 | > 0 |
| Aumento fatica per intensità e secondo | 0,016 | ≥ 0 |
| Recupero fatica per secondo | −0,025 | ≤ 0 |
| Ampiezza rumore | 0,7 | ≥ 0 |

- L'identificativo deve essere presente e non deve già appartenere a un altro profilo.
- Un parametro mancante, non finito o fuori dal proprio intervallo deve far rifiutare l'intera
  definizione prima di avviare la simulazione; non si devono sostituire valori mancanti con zero.
- Il messaggio d'errore deve indicare il profilo `HYPERTENSIVE` e il parametro non valido, così
  l'utente può capire perché la simulazione non è partita.
- Il profilo valido deve essere registrato, comparire nelle selezioni esistenti ed essere usato
  dal simulatore tramite il calcolo condiviso.

## E1-36 — Compatibilità dei quattro profili forniti

La modifica del simulatore deve conservare i profili originali `ATHLETIC`, `CARDIAC_REHAB`,
`FRAGILE_ELDERLY` e `PULMONARY_COPD`, anche quando vengono aggiunti altri profili.
Questi requisiti definiscono i controlli di compatibilità; l'esecuzione dei controlli e i test
sono previsti nelle task successive.

- Il registro dei profili integrato deve contenere tutti e quattro gli identificativi originali.
- Ogni identificativo deve comparire una sola volta; un identificativo nullo o duplicato rende
  non valida la configurazione e deve essere rifiutato con un errore che indichi il problema.
- Ogni profilo deve essere reperibile tramite il registro, selezionabile nei menu che accettano
  un profilo paziente e utilizzabile per creare e avviare una simulazione.
- Per ogni profilo, il simulatore deve produrre un campione iniziale e campioni dopo uno o più
  passi validi. I campioni devono avere tempo trascorso non negativo, valori numerici finiti,
  frequenza cardiaca tra 40 e 220 BPM, SpO₂ tra 70% e 100%, fatica tra 0 e 10 e dolore tra 0 e 10.
- L'aggiunta di altri profili non deve rimuovere i profili originali né alterarne parametri o
  comportamento già forniti.
- Se un controllo di compatibilità fallisce, la verifica deve fallire e indicare chiaramente
  profilo e condizione non rispettata; non si deve considerare valida una configurazione
  parziale.

## Identità e compatibilità

- Ogni profilo deve avere un identificatore non nullo e univoco.
- I profili già supportati devono restare disponibili: `ATHLETIC`, `CARDIAC_REHAB`,
  `FRAGILE_ELDERLY` e `PULMONARY_COPD`.
- Aggiungere un profilo non deve cambiare i parametri o il comportamento dei profili esistenti.
- Il profilo deve poter essere selezionato nei punti dell’applicazione che accettano un profilo
  paziente.

## Validità dei parametri

- La frequenza cardiaca a riposo deve essere compresa tra 40 e 220 BPM.
- La saturazione di ossigeno a riposo deve essere compresa tra 70% e 100%.
- I valori numerici devono essere finiti; `NaN` e valori infiniti non sono ammessi.
- I coefficienti di adattamento fisiologico devono essere maggiori di zero.
- L’ampiezza del rumore e i coefficienti di risposta allo sforzo devono essere maggiori o uguali
  a zero.
- Il contributo della fatica deve essere maggiore o uguale a zero durante lo sforzo e minore o
  uguale a zero durante il recupero.
- I valori che non rispettano questi vincoli devono essere rifiutati con un errore chiaro, senza
  creare un profilo parzialmente valido.

## Comportamento comune del simulatore

- La simulazione continua a rispettare i limiti fisiologici già applicati a frequenza cardiaca,
  saturazione, fatica e intensità dell’esercizio.
- Il seed deve continuare a rendere ripetibile la sequenza simulata.
- Perturbazione, penalità legata all’ipossia e calcolo del dolore restano regole comuni del
  simulatore; i profili forniscono i propri parametri senza duplicare il calcolo generale.
