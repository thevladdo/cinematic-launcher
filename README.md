<p align="center">
  <img src="docs/images/banner.svg" width="100%" alt="Cinematic, a tablet launcher for films and series. Streaming apps, viewing hours, news and weather on one Android home screen.">
</p>

<p align="center">
  <a href="https://github.com/thevladdo/cinematic-launcher/releases/latest/download/Cinematic.apk"><img src="docs/images/download-apk.svg" height="110" alt="Download the Android APK"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.2-8b45ff?style=flat-square&labelColor=11121c" alt="Version 1.2">
  <img src="https://img.shields.io/badge/Android-13%2B-27a9bd?style=flat-square&labelColor=11121c" alt="Android 13 or later">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-1a7fdb?style=flat-square&labelColor=11121c" alt="Kotlin and Jetpack Compose">
</p>

<p align="center">
  <img src="docs/images/hero.webp" width="100%" alt="Three tablets with the three layouts of the Cinematic home screen. The one in front shows The Last of Us on the night version of the Horizon background">
</p>

Cinematic is an Android tablet launcher built around films and series. Your streaming apps sit in a row of large cards. Under them, a chart shows how long you used each one this month, day by day. Above them you find what’s new: a series that just came out, the weather, the news about films.

The first time you open it, you choose landscape or portrait, then how the top, the bottom, the background and the app drawer look. You can change all of it later in the settings.

It also has:

- three layouts for the top of the home screen and four charts for the bottom, plus a layout only for portrait
- two app drawers, one with film and series apps first, the other in alphabetical order
- a history of your viewing hours where each month is a cinema, with a seat for every half hour
- cards designed for 82 film and series apps, including local services from Europe, the Americas, Australia and India
- the battery level in the menu
- Google News in the app’s language, in one of 44 others, or in both
- eight animated backgrounds that follow the time of day and the app at the front of the row, or a photo of yours
- larger text, more contrast and less movement, each with its own setting
- an interface in English, Italian, Romanian, French and Spanish
- a second edition for Xiaomi tablets that keeps the HyperOS gestures
- a button to go back to the launcher you had before

It runs on tablets with Android 13 or later, in landscape or portrait. You choose which one, and the screen stays that way when you turn the tablet.

It was designed on a **Redmi Pad 2 Pro** (12.1", 2560×1600, 16:10). The 16:9, 3:2 and 4:3 formats have only been checked on an emulator: if something looks off on your tablet, open an [issue](https://github.com/thevladdo/cinematic-launcher/issues).

## Contents

- [Install](#install)
- [User guide](#user-guide)
- [In italiano](#in-italiano)
- [Privacy](#privacy)
- [Data sources](#data-sources)
- [Development](#development)
- [Legal notes](#legal-notes)
- [License](#license)

## Install

You need a tablet with Android 13 or later.

1. On the tablet, tap the download button at the top of this page or take the APK from the [latest release](https://github.com/thevladdo/cinematic-launcher/releases/latest), and open it. Android asks you to allow installs from the browser or file manager you used.
2. Open **Cinematic** and choose how it looks, or let it choose for you.
3. On the last page of the setup, tap **Default Home** and choose Cinematic. The other permissions are on the same page, and later in the settings.

### Updates

Cinematic looks for a new version on GitHub once a week. When there is one, a red 1 appears on the settings icon and the settings open on **Updates**: **What’s new** shows the notes and **Update** installs it. Your apps, hours and settings stay as they are. To look right away, tap **Check**.

Versions 1.1.2 and 1.1.3 only look when you tap **Check**.

The first time, Android opens the page where you allow Cinematic to install apps. Turn it on and go back: the download starts on its own. Then Cinematic closes, and reopens if it’s your default Home. Some tablets may ask you to confirm each update.

If you have 1.1.1 or an earlier version, install the latest one by hand, over the one you have.

### Permissions

They’re all optional. If you say no to one, you only lose the feature next to it.

| In the settings | What Android asks for | What it’s for |
| --- | --- | --- |
| **Default Home** | Default home app | Opening Cinematic when you go Home |
| **Viewing hours** | Usage access | Counting the time spent in the apps on your home screen |
| **Location** | Approximate location | Weather for your area |
| **Updates** | Installing unknown apps | Installing the new versions of Cinematic |

### If Android refuses usage access

Android restricts this permission for apps that don’t come from a store. The switch is grey, or a message says that access was denied. To allow it:

1. Try to turn it on once. The option you need only appears after a refusal.
2. Go back to Cinematic, which offers to open its own page in the tablet’s settings.
3. Look for **Allow restricted settings**, usually behind the three dots at the top right, and tap it.
4. Try again from Cinematic.

The wording changes between Android and HyperOS versions.

### On Xiaomi tablets

HyperOS turns off its full-screen gestures when the default launcher isn’t Xiaomi’s. With Cinematic as the default, you go back with the buttons at the bottom of the screen.

If you want to keep the gestures, there’s a second edition, `Cinematic-gestures.apk`, in the [latest release](https://github.com/thevladdo/cinematic-launcher/releases/latest). Xiaomi’s launcher stays the default, and an accessibility service opens Cinematic on top of it.

<p align="center">
  <img src="docs/images/gestures.svg" width="100%" alt="You go Home with the usual gesture, Xiaomi’s Home opens because it is still the default launcher, Android reports it to Cinematic’s accessibility service, and Cinematic opens.">
</p>

Play Protect [blocks apps with an accessibility service](https://developers.google.com/android/play-protect/warning-dev-guidance) when they’re downloaded with a browser, so this edition has to be installed from a computer. Turn on USB debugging on the tablet, connect it and run:

```bash
adb install -r Cinematic-gestures.apk
```

Then tap **HyperOS gestures** in Cinematic’s settings, open **Downloaded apps** and turn on **Cinematic: Home with gestures**. Leave Xiaomi’s launcher as the default.

The two editions are the same app. Each one installs over the other and keeps your apps, hours and settings, so you can switch whenever you want.

## User guide

### First start

<p align="center"><img src="docs/images/welcome.webp" width="100%" alt="The first screen, with Hello in large letters over the Aurora background and an arrow to go on"></p>

Cinematic says hello in its five languages, one after the other. Tap anywhere to go on, then pick yours. If Cinematic speaks the language of your tablet, that one has a tick.

Next comes the orientation: landscape or portrait. Landscape is the recommended one, because more apps fit on the screen. Up to here the screen turns with the tablet, then it stays the way you chose and the previews follow it.

<p align="center"><img src="docs/images/welcome-orientation.webp" width="100%" alt="The page that asks the orientation, with a tablet on the left and the two choices on the right. Landscape is marked as recommended"></p>

**Let’s start** opens four questions: the top of the home screen, the bottom, the background and the app drawer. **You choose for me** skips them and keeps the defaults. The last page is for the default Home and the permissions.

<p align="center"><img src="docs/images/welcome-top.webp" width="100%" alt="The first step of the setup, with a preview of the home screen on the left and the three layouts for the top on the right"></p>

For the top, the bottom and the drawer you see a preview next to the options, and it changes as you choose.

<p align="center"><img src="docs/images/welcome-background.webp" width="100%" alt="The third step of the setup, with a tile to add a photo, the eight backgrounds and a tick on the one in use"></p>

For the background you pick from the eight in the library, or add a photo of yours.

If you’re updating from 1.0, you see this once too. Your apps and your hours stay as they were.

### App row

<p align="center"><img src="docs/images/row.webp" width="100%" alt="The app row in edit mode, with a card being dragged and a minus button on the others"></p>

Swipe to move along the row and tap a card to open its app. Cinematic has a card ready for 82 apps, each with its own logo or name, its colours and pictures from series:

- worldwide services, such as Netflix, Prime Video, Disney+, HBO Max, Apple TV, Paramount+ and Crunchyroll
- local services, such as RaiPlay, Mediaset Infinity, NOW, TIMvision, CHILI, france.tv, TF1+, atresplayer, Movistar Plus+, Joyn, ZDF, BBC iPlayer, NPO Start, Viaplay, VOYO and Globoplay
- film shops, free channels and players for your own films, such as MUBI, Rakuten TV, Pluto TV, Plex and Kodi
- apps to rate and keep track of films, such as Letterboxd, Trakt and IMDb

<p align="center"><img src="docs/images/cards.webp" width="100%" alt="Thirty of the app cards, most of them for European services, each with the service’s logo or name next to a picture from a series"></p>

Any other app uses its icon and that icon’s brightest colour. On the card at the front, the picture changes every 12 seconds. YouTube and DAZN have no pictures.

Hold a card to edit the row. You can drag cards to reorder them, take one off with the minus, or add more with **Add app**. Then tap **Done**.

In the settings, **App order** can be **Manual** or **Automatic**. Automatic puts the apps you used most this month first.

### Top of the home screen

<p align="center"><img src="docs/images/tops.webp" width="100%" alt="The three layouts for the top: Opening titles, Poster, News and weather"></p>

There are three layouts, in **Settings > Look**:

- **Opening titles**: a greeting and a few sentences with the weather, a series that came out, the next one and a news story about films. Tap a title to open it
- **Poster**: the series of the moment, with its picture as wide as the screen allows
- **News and weather**: the clock, Google News and the forecast for the next four days

In portrait there’s a fourth, **Reel**. The apps scroll from top to bottom, next to a chart with one line per day. It takes the whole home screen, so there’s no chart to choose for the bottom.

<p align="center"><img src="docs/images/portrait.webp" width="100%" alt="Three tablets in portrait, with Opening titles, Poster and Reel"></p>

The series come from TVmaze’s calendar, once a day. Cinematic prefers the services you have on the tablet. If the one it mentions isn’t installed, a tap opens the series’ page on TVmaze.

### Viewing hours

<p align="center"><img src="docs/images/charts.webp" width="100%" alt="The four charts for the bottom: Wave, Seats, Reel and Columns"></p>

You can draw the month as a **Wave**, as **Seats** in a cinema, as a **Reel** or as **Columns**. All four use one colour per app and show the month’s total and the difference from the previous month. Tap it to open the history. In the first month, when there’s nothing to compare yet, tap **See the history**.

<p align="center"><img src="docs/images/hours.webp" width="100%" alt="The history of December as a cinema, with a coloured seat for every half hour and the previous months at the bottom"></p>

In the history every month is a cinema. Each day is a column of seats, and half an hour of film takes one. If you watch for more than four hours in a day, that day’s seats are worth more, so they still fit. Tap a month at the bottom to put it on stage.

Letterboxd, Trakt and the other apps to keep track of films aren’t counted.

Cinematic counts the time an app is on screen, not whether something is playing, so browsing the catalogue counts too. It only sees what you watch on this tablet.

Android keeps usage events for just a few days, so Cinematic saves the totals twice a day. The history starts when you turn on usage access, plus the few earlier days Android still remembers.

### News

The **News and weather** layout holds 15 articles, three per page, and refreshes every half hour while the home screen is open. In the settings you can choose:

- **Language**: the app’s language, the custom one, or both
- **Custom language**: any of the 44 other languages Google News is published in. It appears when you pick **Custom** or **Both**, and starts on Romanian, or on English if the app is already in Romanian
- **Topics**: up to nine, with **Film and series** already on in a new install. With none selected, you get the front page

These choices need **News and weather** at the top. With the other two layouts they’re greyed out, and a button takes you to where you can change it. **Opening titles** and **Poster** only use news about films, in the app’s language, and skip TV listings, series and streaming.

If Google News has an edition for your country in that language, you get that one. Otherwise you get the main edition for the language, such as the French one for French. In a few of the smaller editions some topics are empty.

The articles you open affect which ones you see next. Up to two thirds of the panel can go to topics and words you’ve opened before, while the rest follows Google’s order. Older taps count less: their weight halves every 14 days. **Reset**, under **Your taste**, clears what Cinematic has learned.

### Weather

The current temperature and the next four days for your area. Tap it to open Google’s weather page. In the other layouts you only see the current weather.

### All apps

<p align="center"><img src="docs/images/drawer.webp" width="100%" alt="The two app drawers: Classic, with the alphabet index, and Cinematic, with films and series in the front row"></p>

Swipe up to open the drawer. **Cinematic** puts films and series in the front row, with their pictures, and everything else below. In portrait the films take two rows when there are more than three and the other apps need no more than four. **Classic** lists every app in alphabetical order: slide a finger over the letters to highlight the apps under each one. Both have a search field. Hold an app to add it to the row, remove it from there, or open its Android info page.

### Backgrounds

<p align="center"><img src="docs/images/backgrounds.webp" width="100%" alt="The eight backgrounds, Prism, Horizon, Film, Satin, Ribbed, Projector, Aurora and Dunes, and below them Dunes in the morning, afternoon, evening and at night"></p>

Tap **Change background** in the settings to open the library. There are eight animated backgrounds: Prism, Horizon, Film, Satin, Ribbed, Projector, Aurora and Dunes. Each one is bright in the morning, warm in the afternoon, blue in the evening and almost black at night, mixed with the colour of the app at the front of the row.

<p align="center"><img src="docs/images/library.webp" width="100%" alt="The background library, and the page of one background with its preview, the choice of light and the button to use it"></p>

Tap one to see it on your home screen. The preview goes through the day, and you can move the slider to stop it at the hour you want to see. **Follows the day** keeps the light changing. **Always the same** holds the one you choose. Nothing changes until you tap **Use this background**. In the library, a tick marks the one in use.

You can also use a photo. It doesn’t move or change with the hour. The brighter it is, the more Cinematic darkens it, so the text stays readable. To replace it, tap **Edit** on the photo in the library.

### Settings

<p align="center"><img src="docs/images/settings.webp" width="100%" alt="The settings panel, with the look and the permissions on the left, app order and news on the right"></p>

The look, the accessibility settings, the permissions, the language and the updates are on the left, app order and news on the right. The side bar stays in sight, and its buttons still work. In portrait there’s a single column, and the menu is at the bottom.

**Orientation**, under **Look**, switches between landscape and portrait.

The ring under the gear is the battery. It’s white, turns amber as the charge drops and red from 15% down. A bolt means the tablet is charging.

### Accessibility

<p align="center"><img src="docs/images/accessibility.webp" width="100%" alt="The accessibility page, with a preview of the home screen on the left and the contrast settings open on the right"></p>

In **Settings > Accessibility**, tap an item to open its settings. The preview next to them changes as you choose.

| Item | What you can change |
| --- | --- |
| **Text** | **Large** or **Very large** |
| **Contrast** | How dark the background gets, in four steps from 30% to 90%, lighter text, and a solid menu bar |
| **Movement** | A background that stays still, and fades in place of slides and zooms |

Everything starts on **Auto**, which follows the tablet’s own font size, contrast and animation settings. If both the tablet and Cinematic ask for something, the one that helps more wins. Cinematic never changes the tablet’s settings. Screen readers, magnification and colour correction stay there, and **Tablet accessibility** opens that page.

### Going back to your launcher

Tap **Back to your launcher** in the settings. Cinematic stops being the Home and the launcher you had before opens. If you have more than one, Android asks which.

Cinematic stays installed with its history and settings. The next time you open it, it asks which Home you want to use. In the gestures edition you don’t have to turn the accessibility service on again.

### Language

Cinematic follows the tablet’s language. If the tablet uses one that isn’t among the five, the interface is in English. You can pick one yourself at the start of the setup. Later, use **App language** in Cinematic’s settings, or the app’s language page in Android’s settings.

The 12 or 24-hour clock and the temperature unit follow the tablet’s settings.

## In italiano

Cinematic è un launcher Android per tablet, pensato per chi il tablet lo usa soprattutto per guardare film e serie. Funziona sui tablet con Android 13 o successivo, in orizzontale o in verticale: lo scegli tu, e lo schermo resta così anche se giri il tablet. È disegnato su un Redmi Pad 2 Pro.

Nella home trovi le tue app in una riga di card e le ore di visione del mese giorno per giorno. In alto scegli cosa vedere: poche righe con meteo, serie appena uscite e notizie di cinema, la locandina della serie del momento, oppure Google News e le previsioni. Con uno swipe verso l’alto si apre l’elenco di tutte le app. Nel menu c’è il livello della batteria. Gli sfondi animati sono otto e cambiano con l’ora e con l’app in primo piano. Al loro posto puoi mettere una tua foto.

La prima volta che apri Cinematic scegli la lingua e l’orientamento, poi come vuoi la parte alta, la parte bassa, lo sfondo e il cassetto delle app. Ritrovi tutto nelle impostazioni.

L’interfaccia segue la lingua del tablet, ma puoi sceglierne un’altra, all’inizio o dalle impostazioni, fra italiano, inglese, romeno, francese e spagnolo. Le notizie possono arrivare nella lingua dell’app, in un’altra a tua scelta fra 44 o in entrambe.

In **Impostazioni > Accessibilità** puoi ingrandire i testi, scurire lo sfondo e ridurre il movimento, una voce alla volta. Finché lasci tutto su **Auto**, Cinematic segue il tablet. Le impostazioni del tablet non le tocca mai.

Per installarlo, scarica l’APK dall’[ultima release](https://github.com/thevladdo/cinematic-launcher/releases/latest) sul tablet e aprilo. Nell’ultima pagina della configurazione tocca **Home predefinita** e scegli Cinematic. Lì trovi anche le altre autorizzazioni, tutte facoltative.

Una volta alla settimana Cinematic cerca una nuova versione. Se c’è, sull’icona delle impostazioni compare un 1 rosso: aprile e tocca **Aggiorna**. Per cercarla subito c’è **Controlla**, in fondo alle impostazioni. La prima volta Android ti chiede di autorizzare Cinematic a installare app. Le app, le ore e le impostazioni restano come sono.

Android può negare l’accesso ai dati di utilizzo, perché l’app non arriva da uno store. In quel caso torna su Cinematic, che ti propone di aprire la sua scheda nelle impostazioni del tablet. Cerca la voce che consente le impostazioni con restrizioni, di solito nei tre puntini in alto a destra, toccala e riprova.

Sui tablet Xiaomi le gesture a schermo intero funzionano solo con il launcher di Xiaomi. Con Cinematic predefinito torni indietro con i pulsanti in fondo allo schermo. Se vuoi tenere le gesture c’è una seconda edizione, `Cinematic-gestures.apk`, da installare con il computer. I passaggi sono in [On Xiaomi tablets](#on-xiaomi-tablets).

Per tornare al launcher che avevi, tocca **Torna al tuo launcher** nelle impostazioni. Quando riapri Cinematic, ti viene chiesto quale Home vuoi usare.

Puoi usarlo gratis per scopi personali e non commerciali, e modificarlo per te. Non puoi venderlo né ridistribuirlo: per farlo conoscere, manda il link a questa pagina. Le regole complete sono nella sezione [License](#license).

## Privacy

There’s no account, no analytics and no server of ours. Viewing hours, settings and news preferences stay in the app’s storage on the tablet. If Android backup is on, it can include the hours, the settings and the background photo, but not the news preferences.

If you use a photo as the background, Android only gives Cinematic the one you pick. The app keeps a copy in its own storage.

To work, the app contacts these services:

| Service | What it receives |
| --- | --- |
| Google News | Requests for the news feeds you chose, with their language and country |
| News sites | A request for each article shown, to get its picture |
| Open-Meteo | Your approximate position, rounded to two decimals (about 1 km) |
| Android’s geocoder | Your approximate position, to get the name of the town |
| TVmaze | Requests for the calendar of new episodes and for the series pictures |
| GitHub | A request for the latest version once a week, when you tap **Check** and, if an update is waiting, when Cinematic restarts. One for the APK when you tap **Update** |

The gestures edition has an accessibility service. It only receives window changes from Xiaomi’s launcher. It can’t read what’s on the screen.

## Data sources

- **Release dates:** [TVmaze](https://www.tvmaze.com/api), [CC BY-SA](https://creativecommons.org/licenses/by-sa/4.0/).
- **Series pictures:** also from TVmaze, but that license doesn’t cover them. They belong to the studios and broadcasters of each series, including the ones visible in the screenshots on this page.
- **Weather:** [Open-Meteo](https://open-meteo.com/), [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- **News:** the RSS feeds of [Google News](https://news.google.com/). The feeds have no pictures, so Cinematic finds them through a Google request that isn’t documented. If it stops working, the titles stay and the pictures go.
- **Font:** [Hanken Grotesk](https://github.com/marcologous/hanken-grotesk), under the [SIL Open Font License](licenses/HankenGrotesk-OFL.txt). It’s included in the app.

## Development

You need JDK 17 or later and the Android 36 SDK. Set its path in `ANDROID_HOME` or in `local.properties`.

```bash
git clone https://github.com/thevladdo/cinematic-launcher.git
cd cinematic-launcher
./gradlew :app:assembleStandardRelease
```

The APK ends up in `app/build/outputs/apk/standard/release/`. For the edition with the HyperOS gestures, run `:app:assembleGesturesRelease`. The only difference is the accessibility service, declared in `app/src/gestures/AndroidManifest.xml`.

Both are signed with the debug key of the computer that builds them, and Android only updates an app when the key matches. To move from a published APK to one you built, you have to uninstall the first, which also deletes the history.

To publish a version, raise `versionCode` and `versionName`, and create a GitHub release whose tag is the version with a `v` in front, such as `v1.1.2`. Attach the two APKs as `Cinematic.apk` and `Cinematic-gestures.apk`. The download button always points to the first one in the latest release, and the app looks for the tag and for the file of its own edition.

### Project layout

The code is in `app/src/main/java/cinematic/launcher/`.

| Path | Contents |
| --- | --- |
| `MainActivity.kt`, `Model.kt` | Startup, home screen state, opening apps |
| `HomeRedirectService.kt` | The accessibility service of the gestures edition |
| `data/` | Viewing hours, news, news preferences, new series, weather, pictures, updates |
| `ui/` | The interface in Jetpack Compose, one file per part |
| `ui/Background.kt`, `ui/Shaders.kt` | The backgrounds, eight AGSL shaders |
| `ui/Look.kt`, `ui/Studio.kt` | What can be chosen about the look, and the screens to choose it |
| `ui/Accessibility.kt` | Text size, contrast and movement, and the screen to choose them |

The texts are in `app/src/main/res/values/strings.xml`, with one `values-…` folder for each other language.

The interface is laid out on a canvas of 1920×1200, or 1200×1920 in portrait. `MainActivity` sets the density to fit the screen, so `1.dp` is one unit of that canvas.

### Tests

```bash
./gradlew :app:testStandardDebugUnitTest
```

They run on the computer with Robolectric, no tablet or emulator needed. They cover how hours are counted, news selection, saved data and the main screens, including a check that no label is cut off in any of the five languages at the largest text size. The first run downloads Robolectric’s Android libraries.

The shaders need a real GPU, so in the tests those backgrounds come out black. Check them on a device.

The screenshots on this page use made-up hours, news, weather and release dates.

## Legal notes

Cinematic is an independent project. It isn’t on Google Play, and it isn’t affiliated with or endorsed by Netflix, Amazon, Disney, Warner Bros. Discovery, Google, Xiaomi or TVmaze. Names, logos and series pictures belong to their owners. They appear here only to identify the apps and to show what Cinematic looks like. If something is yours and you want it removed, open an [issue](https://github.com/thevladdo/cinematic-launcher/issues).

The Android robot is reproduced or modified from work created and shared by Google and used according to terms described in the [Creative Commons 3.0 Attribution License](https://creativecommons.org/licenses/by/3.0/).

It doesn’t play or download films. It opens the apps already on the tablet.

## License

Cinematic is source available. You can read the code, build it, install it on your own devices and on those of the people you live with, and change it for personal, noncommercial use. You can’t sell it, use it in a business or distribute it on Google Play, F-Droid, APK sites or anywhere else, not even for free or under another name. To share it, send the link to this page.

- [LICENSE](LICENSE): the PolyForm Strict License 1.0.0
- [ADDITIONAL-PERMISSIONS.md](ADDITIONAL-PERMISSIONS.md): what you may do beyond it, such as changing Cinematic for yourself, forking it to propose a change or showing it in a review
- [THIRD-PARTY.md](THIRD-PARTY.md): fonts, icons, libraries, logos and pictures that belong to others and keep their own terms
- [CONTRIBUTING.md](CONTRIBUTING.md): what you agree to when you open a pull request

This is a summary. The files above are what counts, for the code and for the published APKs.
