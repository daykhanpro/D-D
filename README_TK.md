# Duygy damjalary — Kotlin + Firebase

## Häzirki ýagdaý
Bu başlangyç taslama Google hasaby bilen giriş, umumy sözler lentasy, söz goşmak,
Like/Unlike, komment ýazmak we öz sözüňi pozmak mümkinçiliklerini öz içine alýar.

## Firebase-e birikdirmek
1. Firebase Console-da `Duygy damjalary` atly Firebase taslamasyny dörediň.
2. Android app goşuň. Package name takyk: `com.duygy.damjalary`.
3. `google-services.json` faýlyny ýükläp alyň.
4. Faýly şu ýere ýerleşdiriň: `app/google-services.json`.
5. Firebase Authentication -> Sign-in providers bölüminde Google girişini açyň.
6. Firestore Database dörediň.
7. Firebase Console -> Firestore -> Rules bölüminde kök bukjadaky `firestore.rules`
   faýlynyň mazmunyny goýup, Publish basyň.
8. Google girişini sazlamak üçin Firebase Project settings -> Your apps bölüminde
   SHA certificate fingerprints goşuň. GitHub Actions bilen ýygnalan debug APK üçin
   SHA-1 barmak yzyny GitHub Actions loglaryndan ýa-da öz Android build gurşawyňyzdan
   alyp, Firebase-e goşmaly. Soňra täze `google-services.json` ýükläp alyň.

## GitHub arkaly APK ýygnamak
1. Taslamanyň ähli faýllaryny GitHub repository-ä ýükläň.
2. `app/google-services.json` faýlyny hem goşuň (bu faýl parol däl, ýöne taslamaňyza mahsus konfigurasiýa maglumatlaryny saklaýar).
3. Actions bölümine giriň.
4. `Build Duygy damjalary APK` workflow-y saýlap, Run workflow basyň.
5. Netijede `Duygy damjalary-debug-arm64` atly artifact-dan APK alyň.

## Üns beriň
- Google Sign-In üçin `default_web_client_id` Google Services plugin tarapyndan
  `google-services.json` içindäki OAuth maglumatlaryndan döredilýär.
- Firebase Console-da Google provider-i açman Google giriş işlemez.
- Bu taslama başlangyç MVP. Köpçülige çykarmanka Firestore Rules-i aýratyn barlamak,
  spam/report/moderation gurallaryny we gizlinlik beýannamasyny goşmak gerek.
- Debug APK diňe synag üçin. Google Play üçin release signing aýratyn sazlanmaly.


## XML barada
Programmanyň ähli ekranlary Jetpack Compose bilen Kotlin-de ýazylan; layout XML,
menu XML ýa-da drawable XML ulanylmaýar. Android platformasynyň hökmany talaby
bolany üçin diňe `AndroidManifest.xml` galýar. Gradle sazlamalary hem Kotlin DSL
(`.gradle.kts`) görnüşindedir.
