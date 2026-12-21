# Manutenzione del fork CarLink

Quando si aggiorna il fork o si prepara una release, controllare separatamente il ramo `main` dei tre progetti originali:

- [CarLink](https://github.com/F-e-n-y-x/CarLink)
- [DiAuto per Android Auto](https://github.com/shihabal3amri/DiAuto)
- [DiPlay per CarPlay](https://github.com/shihabal3amri/DiPlay)

Integrare gli aggiornamenti di DiAuto e DiPlay anche se CarLink originale usa ancora una revisione precedente. Quando CarLink integra a sua volta un motore, mantenere la revisione più recente già adottata e incorporare gli adattamenti di CarLink compatibili.

Nei conflitti, preservare le ottimizzazioni compatibili sia di CarLink originale sia di questo fork. Verificare in particolare il recupero delle connessioni, il canale Wi-Fi Direct, i log diagnostici, i comandi al volante, l’italiano e l’aggiornamento manuale dal repository del fork. Se una modifica originale sostituisce un fix locale, verificare che ne mantenga il comportamento prima di rimuovere il codice duplicato.

Seguire [la procedura di integrazione dei motori](docs/VENDOR_CHANGES.md) e aggiornare lì le revisioni effettivamente integrate. Compilare il fork, verificare le suite dei motori e indicare quali prove su autoradio restano da fare.

Lo stato dell'ultima sincronizzazione e i commit raggiunti sono in [docs/FORK_MEMORY.md](docs/FORK_MEMORY.md).
