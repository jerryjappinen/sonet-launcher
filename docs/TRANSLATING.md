# Languages in Sonet

| Language | File | What's in it |
|---|---|---|
| American English | `app/src/main/res/values/strings.xml` | Every text. The source for all other languages, and what people see whose language Sonet doesn't have. |
| British English | `app/src/main/res/values-en-rGB/strings.xml` | Only texts that differ from American English. Android also uses it for other international English, such as Australian. |
| Finnish | `app/src/main/res/values-fi/strings.xml` | Every text. |
| German | `app/src/main/res/values-de/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Dutch | `app/src/main/res/values-nl/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Swedish | `app/src/main/res/values-sv/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Danish | `app/src/main/res/values-da/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| French | `app/src/main/res/values-fr/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Spanish | `app/src/main/res/values-es/strings.xml` | Every text. For Spain and Latin America alike. Not reviewed yet by someone who speaks it. |
| Italian | `app/src/main/res/values-it/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Brazilian Portuguese | `app/src/main/res/values-pt-rBR/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| European Portuguese | `app/src/main/res/values-pt-rPT/strings.xml` | Every text. Android also uses it for other Portuguese outside Brazil, such as Angolan. Not reviewed yet by someone who speaks it. |
| Greek | `app/src/main/res/values-el/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Polish | `app/src/main/res/values-pl/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Czech | `app/src/main/res/values-cs/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Ukrainian | `app/src/main/res/values-uk/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Hindi | `app/src/main/res/values-hi/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Irish | `app/src/main/res/values-ga/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Japanese | `app/src/main/res/values-ja/strings.xml` | Every text. Not reviewed yet by someone who speaks it. |
| Simplified Chinese | `app/src/main/res/values-zh-rCN/strings.xml` | Every text. Android also uses it for Singapore, but not for Taiwan or Hong Kong, which use Traditional Chinese. Not reviewed yet by someone who speaks it. |
| Indonesian | `app/src/main/res/values-in/strings.xml` | Every text. Android uses the language's old code, *in*, for the folder. Not reviewed yet by someone who speaks it. |
| Hebrew | `app/src/main/res/values-iw/strings.xml` | Every text. Written from right to left. Android uses the language's old code, *iw*, for the folder. Not reviewed yet by someone who speaks it. |

Sonet follows the phone's language. People can also choose another one for Sonet alone, in Android's
settings under **Apps → Sonet Launcher → Language**.

What the build checks (Android's lint, on every pull request): nothing is missing or left over in a
language, plurals have the forms that language needs, and placeholders such as `%1$s` match. It
can't tell whether a translation is *right*, or still right after the English changed: that's what
the steps below are for.

## A. While developing a feature

1. **Write the American English text first**, in `values/strings.xml`. Never write text in the code,
   and don't put sentences together from parts: the order of words differs between languages.
   Use a placeholder, or `plurals` for a number of things.
2. **Add a comment above it** if it's not clear where it shows or what it means. Say if space is
   tight, or if it's only for screen readers.
3. **British English:** add the text only if its spelling or words differ (*colour, centre,
   customise, licence*).
4. **Every other language:** add the translation in the same pull request, with the words from
   [Words to use](#words-to-use). If it hasn't been reviewed by someone who speaks the language, say so in the pull
   request.
5. **If you change what an English text means**, update its translations too. If the meaning is new,
   give it a new name: then the build fails until every language has it.
6. **Look at it on a device** in English. If space is tight, look at a long language too, such as
   German or Finnish, which are often a third longer. All languages are for [before a
   release](#b-before-a-release). This switches only Sonet, and the second command switches it back:

   ```bash
   adb shell cmd locale set-app-locales com.lateralnord.sonetlauncher --locales fi
   ```

   ```bash
   adb shell cmd locale set-app-locales com.lateralnord.sonetlauncher --locales ""
   ```

7. **Check the build:** `./gradlew :app:lintDebug`.

Names, such as *Sonet Launcher*, have `translatable="false"` and are only in `values`.

## B. Before a release

1. **List what changed** since the last release:

   ```bash
   scripts/translations.py
   ```

2. **Go through every `CHECK`**: a translation that stayed the same while the English changed, or a
   text that may need British spelling. Fix it, or leave it if it's still right.
3. **Have someone who speaks the language read the new and changed texts**, next to the English.
4. **Look at the changed screens** in every language, also with a large font. Switch languages as in A6. Include the launcher preferences, the "…" menu,
   the wallpaper menu, Lock and About.
5. Merge any fixes into `main`, then carry on with [RELEASING.md](RELEASING.md).

Release notes on GitHub are in American English. **Google Play** has its own release notes, description
and screenshots for each language: update those there.

## Adding a language

1. Copy `values/strings.xml` to `values-<language>/strings.xml`, such as `values-sv` for Swedish, and
   translate it. Leave out texts with `translatable="false"`, and `tools:locale`.
2. Give `plurals` the forms that the language needs; the build says which are missing.
3. Look up the words Android itself uses in that language, and add a table for it below. Then add
   the language to the table at the top.
4. Have it reviewed, and go through all of Sonet in that language, including with a large font. For a
   language written from right to left, check the layout too.
   *Left* in the names of the app list styles is *Right* there, and names such as *Chrome* in the
   middle of a sentence shouldn't move its punctuation.

It shows up in Android's language settings by itself.

## Words to use

Plain and short, as in Android's own settings. Sonet is also for people who aren't used to
smartphones: leave out jargon, idioms and wordplay.

**American English:** *Color, center, customize.* Sentence case (*Hidden apps*, not *Hidden Apps*), and
no period after a label. Contractions are fine (*can't*), and used throughout.

**Finnish:** speaks to the reader as *sinä*, and uses Android's own words where there are any.

| English | Finnish |
|---|---|
| app | sovellus |
| app info | sovelluksen tiedot |
| folder | kansio |
| home screen, home app | aloitusnäyttö |
| icon | kuvake |
| long press | painaa pitkään |
| lock, unlock | lukitse, poista lukitus |
| notification dot | pistemerkki |
| round button | pyöreä painike |
| section | osio |
| shortcut | pikakuvake |
| status bar | tilapalkki |
| uninstall | poista asennus |
| wallpaper | taustakuva |
| widget | widget (widgetit, widgetejä) |

**German:** speaks to the reader as *du*.

| English | German |
|---|---|
| app | App |
| app info | App-Info |
| folder | Ordner |
| home screen | Startbildschirm |
| home app | Start-App |
| icon | Symbol |
| long press | lange drücken, gedrückt halten |
| lock, unlock | sperren, entsperren |
| notification dot | Benachrichtigungspunkt |
| round button | runde Schaltfläche |
| section | Abschnitt |
| shortcut | Verknüpfung |
| status bar | Statusleiste |
| uninstall | deinstallieren |
| wallpaper | Hintergrund |
| widget | Widget (Widgets) |

**Dutch:** speaks to the reader as *je*.

| English | Dutch |
|---|---|
| app | app (apps) |
| app info | app-info |
| folder | map |
| home screen | startscherm |
| home app | startscherm-app |
| icon | icoon (iconen) |
| long press | vasthouden |
| lock, unlock | vergrendelen, ontgrendelen |
| notification dot | meldingsstipje |
| round button | ronde knop |
| section | sectie |
| status bar | statusbalk |
| uninstall | deïnstalleren |
| wallpaper | achtergrond |
| widget | widget (widgets) |

**Swedish:** speaks to the reader as *du*.

| English | Swedish |
|---|---|
| app | app (appar) |
| app info | appinformation |
| folder | mapp |
| home screen | startskärm |
| home app | startskärm |
| icon | ikon |
| long press | trycka länge, hålla fingret på |
| lock, unlock | lås, lås upp |
| notification dot | aviseringsprick |
| round button | rund knapp |
| section | avsnitt |
| status bar | statusfält |
| uninstall | avinstallera |
| wallpaper | bakgrund |
| widget | widget (widgetar) |

**Danish:** speaks to the reader as *du*.

| English | Danish |
|---|---|
| app | app (apps) |
| app info | appinfo |
| folder | mappe |
| home screen | startskærm |
| home app | startapp |
| icon | ikon (ikoner) |
| long press | holde fingeren nede, holde fingeren på |
| lock, unlock | låse, låse op |
| notification dot | notifikationsprik |
| round button | rund knap |
| section | sektion |
| status bar | statusbjælke |
| uninstall | afinstallere |
| wallpaper | baggrund |
| widget | widget (widgets) |

**French:** speaks to the reader as *vous*. A colon has a non-breaking space before it (`\u00A0`).

| English | French |
|---|---|
| app | appli |
| app info | infos sur l'appli |
| folder | dossier |
| home screen | écran d'accueil |
| home app | écran d'accueil |
| icon | icône |
| long press | appui prolongé |
| lock, unlock | verrouiller, déverrouiller |
| notification dot | pastille de notification |
| round button | bouton rond |
| section | section |
| status bar | barre d'état |
| uninstall | désinstaller |
| wallpaper | fond d'écran |
| widget | widget |

**Spanish:** speaks to the reader as *tú*. Where there's a choice, use words that work in both Spain and Latin America.

| English | Spanish |
|---|---|
| app | aplicación |
| app info | información de la aplicación |
| folder | carpeta |
| home screen | pantalla de inicio |
| home app | pantalla de inicio |
| icon | icono |
| long press | mantener pulsado |
| lock, unlock | bloquear, desbloquear |
| notification dot | punto de notificación |
| round button | botón redondo |
| section | sección |
| status bar | barra de estado |
| uninstall | desinstalar |
| wallpaper | fondo de pantalla |
| widget | widget |

**Italian:** speaks to the reader as *tu*. What's said about an app or a folder is feminine, like *app* and *cartella*.

| English | Italian |
|---|---|
| app | app (le app) |
| app info | informazioni app |
| folder | cartella |
| home screen | schermata Home |
| home app | app iniziale |
| icon | icona (icone) |
| long press | tenere premuto |
| lock, unlock | bloccare, sbloccare |
| notification dot | indicatore di notifica |
| round button | pulsante rotondo |
| section | sezione |
| status bar | barra di stato |
| uninstall | disinstallare |
| wallpaper | sfondo |
| widget | widget (i widget) |

**Brazilian Portuguese:** speaks to the reader as *você*.

| English | Brazilian Portuguese |
|---|---|
| app | app (o app) |
| app info | informações do app |
| folder | pasta |
| home screen | tela inicial |
| home app | app de início |
| icon | ícone |
| long press | tocar e pressionar |
| lock, unlock | bloquear, desbloquear |
| notification dot | ponto de notificação |
| round button | botão redondo |
| section | seção |
| status bar | barra de status |
| uninstall | desinstalar |
| wallpaper | plano de fundo |
| widget | widget |

**European Portuguese:** speaks to the reader formally, without *você* or *tu*.

| English | European Portuguese |
|---|---|
| app | app (a app) |
| app info | informações da app |
| folder | pasta |
| home screen | ecrã principal |
| home app | ecrã principal |
| icon | ícone |
| long press | tocar sem soltar |
| lock, unlock | bloquear, desbloquear |
| notification dot | ponto de notificação |
| round button | botão redondo |
| section | secção |
| status bar | barra de estado |
| uninstall | desinstalar |
| wallpaper | imagem de fundo |
| widget | widget |

**Greek:** speaks to the reader politely, in the plural (*εσείς*). Buttons and menu items are nouns (*Κλείδωμα*), as in
Android. Names come before or after a colon where something would otherwise have to agree with them.

| English | Greek |
|---|---|
| app | εφαρμογή (εφαρμογές) |
| app info | πληροφορίες εφαρμογής |
| folder | φάκελος |
| home screen | αρχική οθόνη |
| home app | αρχική οθόνη |
| icon | εικονίδιο (εικονίδια) |
| long press | πατώ παρατεταμένα |
| lock, unlock | κλείδωμα, ξεκλείδωμα |
| notification dot | κουκκίδα ειδοποίησης |
| round button | στρογγυλό κουμπί |
| section | ενότητα |
| status bar | γραμμή κατάστασης |
| uninstall | απεγκατάσταση |
| wallpaper | ταπετσαρία |
| widget | γραφικό στοιχείο (γραφικά στοιχεία) |

**Polish:** speaks to the reader as *ty*. Names come before or after a colon where they'd otherwise have to be inflected.

| English | Polish |
|---|---|
| app | aplikacja (aplikacje) |
| app info | o aplikacji |
| folder | folder |
| home screen | ekran główny |
| home app | ekran główny |
| icon | ikona (ikony) |
| long press | nacisnąć i przytrzymać |
| lock, unlock | zablokować, odblokować |
| notification dot | kropka powiadomienia |
| round button | okrągły przycisk |
| section | sekcja |
| status bar | pasek stanu |
| uninstall | odinstalować |
| wallpaper | tapeta |
| widget | widżet (widżety) |

**Czech:** speaks to the reader as *vy*. Names come before or after a colon where something would otherwise have to agree with them.
In longer texts, one-letter words such as *s* and *k* have a non-breaking space after them (`\u00A0`).

| English | Czech |
|---|---|
| app | aplikace |
| app info | o aplikaci |
| folder | složka |
| home screen | plocha |
| home app | vstupní aplikace |
| icon | ikona (ikony) |
| long press | podržet |
| lock, unlock | zamknout, odemknout |
| notification dot | puntík s oznámením |
| round button | kulaté tlačítko |
| section | sekce |
| status bar | stavový řádek |
| uninstall | odinstalovat |
| wallpaper | tapeta |
| widget | widget (widgety) |

**Ukrainian:** speaks to the reader as *ви*. Names are followed by a colon or in «quotation marks», so
that nothing has to agree with them.

| English | Ukrainian |
|---|---|
| app | додаток (додатки) |
| app info | про додаток |
| folder | папка |
| home screen | головний екран |
| home app | головний додаток |
| icon | значок (значки) |
| long press | натиснути і втримувати |
| lock, unlock | заблокувати, розблокувати |
| notification dot | значок сповіщення |
| round button | кругла кнопка |
| section | розділ |
| status bar | рядок стану |
| uninstall | видалити |
| wallpaper | фоновий малюнок |
| widget | віджет (віджети) |

**Hindi:** speaks to the reader as *आप*. Sentences end in a full stop (*.*), not a danda (*।*), as in Android.

| English | Hindi |
|---|---|
| app | ऐप्लिकेशन |
| app info | ऐप्लिकेशन की जानकारी |
| folder | फ़ोल्डर |
| home screen | होम स्क्रीन |
| home app | होम ऐप्लिकेशन |
| icon | आइकॉन |
| long press | दबाकर रखना |
| lock, unlock | लॉक करना, अनलॉक करना |
| notification dot | सूचनाएं बताने वाला डॉट |
| round button | गोल बटन |
| section | सेक्शन |
| status bar | स्टेटस बार |
| uninstall | अनइंस्टॉल करना |
| wallpaper | वॉलपेपर |
| widget | विजेट |

**Irish:** speaks to the reader as *tú*. Android has no Irish of its own, so these are the words other Android apps
use. Names come before or after a colon, so that they don't have to change their first letter.

| English | Irish |
|---|---|
| app | aip (aipeanna) |
| app info | eolas faoin aip |
| folder | fillteán |
| home screen | scáileán baile |
| home app | aip bhaile |
| icon | deilbhín (deilbhíní) |
| long press | brúigh agus coinnigh |
| lock, unlock | glasáil, díghlasáil |
| notification dot | ponc fógra (poncanna fógra) |
| round button | cnaipe cruinn |
| section | rannán |
| status bar | barra stádais |
| uninstall | díshuiteáil |
| wallpaper | cúlbhrat |
| widget | giuirléid (giuirléidí) |

**Japanese:** sentences are polite (*です・ます*), and buttons and menu items are short, without a verb ending where possible.
As in Android, there's a space between Japanese and Latin letters or numbers (*Sonet へようこそ*).

| English | Japanese |
|---|---|
| app | アプリ |
| app info | アプリ情報 |
| folder | フォルダ |
| home screen | ホーム画面 |
| home app | ホームアプリ |
| icon | アイコン |
| long press | 長押し |
| lock, unlock | ロック、ロック解除 |
| notification dot | 通知ドット |
| round button | 丸いボタン |
| section | セクション |
| status bar | ステータスバー |
| uninstall | アンインストール |
| wallpaper | 壁紙 |
| widget | ウィジェット |

**Simplified Chinese:** speaks to the reader as *您*, as Android does. Names are in “quotation marks”, and there's a space
between Chinese and Latin letters or numbers (*关于 Sonet*). Punctuation is full-width (*，。：*).

| English | Simplified Chinese |
|---|---|
| app | 应用 |
| app info | 应用信息 |
| folder | 文件夹 |
| home screen | 主屏幕 |
| home app | 主屏幕应用 |
| icon | 图标 |
| long press | 长按、按住 |
| lock, unlock | 锁定、解锁 |
| notification dot | 通知圆点 |
| round button | 圆形按钮 |
| section | 部分 |
| status bar | 状态栏 |
| uninstall | 卸载 |
| wallpaper | 壁纸 |
| widget | 微件 |

**Indonesian:** speaks to the reader as *Anda*.

| English | Indonesian |
|---|---|
| app | aplikasi |
| app info | info aplikasi |
| folder | folder |
| home screen | layar utama |
| home app | aplikasi layar utama |
| icon | ikon |
| long press | sentuh lama |
| lock, unlock | kunci, buka kunci |
| notification dot | titik notifikasi |
| round button | tombol bulat |
| section | bagian |
| status bar | status bar |
| uninstall | uninstal |
| wallpaper | wallpaper |
| widget | widget |

**Hebrew:** doesn't speak to the reader as a man or a woman: buttons and menu items are nouns (*נעילה*), and
instructions are in the plural (*לוחצים*), as in Android. Sentences don't start with a name such as *Sonet*
or *Chrome*, which can turn them left to right. What's said about an app by its name is about *הפריט*
(the item), as it may be a shortcut too.

| English | Hebrew |
|---|---|
| app | אפליקציה |
| app info | פרטי האפליקציה |
| folder | תיקייה |
| home screen | מסך הבית |
| home app | אפליקציה לדף הבית |
| icon | סמל |
| long press | לחיצה ארוכה |
| lock, unlock | נעילה, ביטול הנעילה |
| notification dot | סימן ההתראות |
| round button | לחצן עגול |
| screen reader | קורא מסך |
| section | קטע |
| shortcut | קיצור דרך |
| status bar | שורת הסטטוס |
| uninstall | הסרת ההתקנה |
| wallpaper | טפט |
| widget | ווידג'ט (ווידג'טים) |
