# Quiz en direct

Quiz et blind test à jouer à plusieurs : la télé affiche les questions, chacun vote sur son téléphone.

- **Jouer ou animer :** https://nagarack.github.io/quiz/
- **Écran télé :** https://nagarack.github.io/quiz/#tv
- **Appli Android :** [quiz.apk](https://nagarack.github.io/quiz/quiz.apk)

Aucun serveur à installer. Les messages passent par un relais MQTT public (EMQX, ou HiveMQ en secours) : n'utilisez que des pseudos.

## Envoyer sur la télé

Dans Chrome, le bouton « Ouvrir sur la télé » passe par Google Cast (Chromecast, Google TV). L'appli Android cherche les télés du Wi-Fi et y ouvre le quiz : Samsung (Tizen), LG (webOS), Chromecast et Google TV (par le récepteur libre DashCast). Pour les autres, elle utilise le partage d'écran d'Android et affiche l'écran télé à part.

L'appli affiche le site : modifier `index.html` suffit pour la mettre à jour. Son code est dans `android/`, celui de la page dans `source/` (à assembler avec `build.js`).
