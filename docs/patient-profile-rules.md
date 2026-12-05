# Regole per aggiungere un profilo paziente

Queste regole definiscono quali profili possono essere registrati nel simulatore e quali
vincoli devono rispettare. In questa task vengono definiti i criteri; la struttura estendibile
dei profili verrà introdotta nella task successiva.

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
