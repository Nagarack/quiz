# Quiz en direct

Quiz et blind test à jouer à plusieurs : la télé affiche les questions, chacun vote sur son téléphone.

- **Jouer ou animer :** https://nagarack.github.io/quiz/
- **Écran télé :** https://nagarack.github.io/quiz/#tv
- **Appli Android :** [quiz.apk](https://nagarack.github.io/quiz/quiz.apk)

Aucun serveur à installer. Les messages passent par un relais MQTT public (EMQX, ou HiveMQ en secours) : n'utilisez que des pseudos.

L'appli affiche le site : modifier `index.html` suffit pour la mettre à jour. Son code est dans `android/`.
