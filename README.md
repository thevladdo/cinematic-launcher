<p align="center">
  <img src="docs/images/banner.svg" width="100%" alt="Cinematic, a tablet launcher for films and series. Streaming apps, viewing hours, news and weather on one Android home screen.">
</p>

<p align="center">
  <a href="https://github.com/thevladdo/cinematic-launcher/releases/latest/download/Cinematic.apk"><img src="docs/images/download-apk.svg" height="110" alt="Download the Android APK"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.1-8b45ff?style=flat-square&labelColor=11121c" alt="Version 1.1">
  <img src="https://img.shields.io/badge/Android-13%2B-27a9bd?style=flat-square&labelColor=11121c" alt="Android 13 or later">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-1a7fdb?style=flat-square&labelColor=11121c" alt="Kotlin and Jetpack Compose">
</p>

<p align="center">
  <img src="docs/images/hero.webp" width="100%" alt="Three tablets with the three layouts of the Cinematic home screen. The one in front shows The Last of Us on the night version of the Prism background">
</p>

Cinematic replaces the tablet’s home screen. Your streaming apps sit in a row of large cards. Under them, a chart shows how long you used each one, day by day, for the current month. Above them you find what’s new: a series that just came out, the weather, the news about films.

The first time you open it, Cinematic asks how you want the top, the bottom, the background and the app drawer to look. You can change all four in the settings.

It also has:

- three layouts for the top of the home screen and four charts for the bottom
- two app drawers, one with film and series apps first, the other in alphabetical order
- a history of your viewing hours where each month is a cinema, with a seat for every half hour
- cards designed for 82 film and series apps, including local services from Europe, the Americas, Australia and India
- Google News in the app’s language, in one of 44 others, or in both
- eight animated backgrounds that follow the time of day and the app at the front of the row, or a photo of yours
- an interface in English, Italian, Romanian, French and Spanish
- a way to keep the HyperOS gestures, which Xiaomi turns off for other launchers
- a button to go back to the launcher you had before

It runs on tablets with Android 13 or later, in landscape only, either way up. The same APK works on Xiaomi tablets and on all the others.

It was designed on a **Redmi Pad 2 Pro** (12.1", 2560×1600, 16:10). The 16:9, 3:2 and 4:3 formats have been checked on an emulator, not on real tablets.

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
3. Tap the gear in the side bar and turn on the permissions you want.

### Permissions

They are all optional. Without one of them, you only lose the feature next to it.

| In the settings | What Android asks for | What it’s for |
| --- | --- | --- |
| **Viewing hours** | Usage access | Counting the time spent in the apps on your home screen |
| **Location** | Approximate location | Weather for your area |
| **Default Home** | Default home app | Opening Cinematic when you go Home |
| **HyperOS gestures** | Accessibility service | The same, on Xiaomi tablets |

The last two are alternatives. Cinematic checks whether the tablet has Xiaomi’s launcher and shows only the one you need.

### On Xiaomi tablets

HyperOS disables its full-screen gestures when the default launcher isn’t Xiaomi’s. So leave **Xiaomi’s launcher as the default**, and turn on the accessibility service called **Cinematic: Home with gestures**.

<p align="center">
  <img src="docs/images/gestures.svg" width="100%" alt="You go Home with the usual gesture, Xiaomi’s Home opens because it is still the default launcher, Android reports it to Cinematic’s accessibility service, and Cinematic opens.">
</p>

> [!TIP]
> Android may refuse to turn on the service because the app didn’t come from a store. Try once, then open Cinematic’s page in the list of apps in the tablet’s settings, tap the three-dot menu and allow restricted settings. After that, the service can be turned on. The wording changes between HyperOS versions.

If you don’t use gestures, skip the service and set Cinematic as the default launcher in the tablet’s settings.

## User guide

### First start

<p align="center"><img src="docs/images/welcome.webp" width="100%" alt="The welcome screen, with a button to start the setup and one to skip it"></p>

**Let’s start** opens four questions: the top of the home screen, the bottom, the background and the app drawer. **You choose for me** skips everything and keeps the defaults.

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

Hold a card to edit the row. You can drag cards to reorder them, take one off with the minus, or add more with **Add app**. Tap **Done** when you’re done.

In the settings, **App order** can be **Manual** or **Automatic**. Automatic puts the apps you used most this month first.

### Top of the home screen

<p align="center"><img src="docs/images/tops.webp" width="100%" alt="The three layouts for the top: Opening titles, Poster, News and weather"></p>

There are three layouts, in **Settings > Look**:

- **Opening titles**: a greeting and a few sentences with the weather, a series that came out, the next one and a news story about films. Tap a title to open it
- **Poster**: the series of the moment, with its picture as wide as the screen allows
- **News and weather**: the clock, Google News and the forecast for the next four days

The series come from TVmaze’s calendar, once a day. Cinematic prefers the services you have on the tablet. If the one it mentions isn’t installed, a tap opens the series’ page on TVmaze.

### Viewing hours

<p align="center"><img src="docs/images/charts.webp" width="100%" alt="The four charts for the bottom: Wave, Seats, Reel and Columns"></p>

You can draw the month as a **Wave**, as **Seats** in a cinema, as a **Reel** or as **Columns**. All four use one colour per app and show the month’s total and the difference from the previous month. Tap the comparison to open the history.

<p align="center"><img src="docs/images/hours.webp" width="100%" alt="The history of December as a cinema, with a coloured seat for every half hour and the previous months at the bottom"></p>

In the history every month is a cinema. Each day is a column of seats, and half an hour of film takes one. If you watch for more than four hours in a day, that day’s seats are worth more, so they still fit. Tap a month at the bottom to put it on stage.

Letterboxd, Trakt and the other apps to keep track of films aren’t counted.

Cinematic counts the time an app is on screen, not whether something is playing. It only sees what you watch on this tablet.

Android keeps usage events for just a few days, so Cinematic saves the totals twice a day. The history starts when you turn on usage access, plus the few earlier days Android still remembers.

### News

The **News and weather** layout holds 15 articles, three per page, and refreshes every half hour while the home screen is open. In the settings you can choose:

- **Language**: the app’s language, the custom one, or both
- **Custom language**: any of the 44 other languages Google News is published in. It appears when you pick **Custom** or **Both**, and starts on Romanian, or on English if the app is already in Romanian
- **Topics**: up to nine, with **Film and series** already on in a new install. With none selected, you get the front page

These choices need **News and weather** at the top. With the other two layouts they’re greyed out, and a button takes you to where you can change it. **Opening titles** and **Poster** only use news about films, in the app’s language.

If Google News has an edition for your country in that language, you get that one. Otherwise you get the main edition for the language, such as the French one for French. In a few of the smaller editions some topics are empty.

The articles you open affect which ones you see next. Up to two thirds of the panel can go to topics and words you’ve opened before, while the rest follows Google’s order. Older taps count less: their weight halves every 14 days. **Reset**, under **Your taste**, clears what Cinematic has learned.

### Weather

The current temperature and the next four days for your area. Tap it to open Google’s weather page. In the other layouts you only see the current weather.

### All apps

<p align="center"><img src="docs/images/drawer.webp" width="100%" alt="The two app drawers: Classic, with the alphabet index, and Cinematic, with films and series in the front row"></p>

Swipe up to open the drawer. **Cinematic** puts films and series in the front row, with their pictures, and everything else below. **Classic** lists every app in alphabetical order: slide a finger over the letters to highlight the apps under each one. Both have a search field. Hold an app to add it to the row, remove it from there, or open its Android info page.

### Backgrounds

<p align="center"><img src="docs/images/backgrounds.webp" width="100%" alt="The eight backgrounds, Prism, Horizon, Film, Satin, Ribbed, Projector, Aurora and Dunes, and below them Dunes in the morning, afternoon, evening and at night"></p>

Tap **Change background** in the settings to open the library. There are eight animated backgrounds: Prism, Horizon, Film, Satin, Ribbed, Projector, Aurora and Dunes. Each one is bright in the morning, warm in the afternoon, blue in the evening and almost black at night, mixed with the colour of the app at the front of the row.

<p align="center"><img src="docs/images/library.webp" width="100%" alt="The background library, and the page of one background with its preview, the choice of light and the button to use it"></p>

Tap one to see it on your home screen. The preview goes through the day, and you can move the slider to stop it at the hour you want to see. **Follows the day** keeps the light changing. **Always the same** holds the one you choose. Nothing changes until you tap **Use this background**. In the library, a tick marks the one in use.

You can also use a photo. It doesn’t move or change with the hour. The brighter it is, the more Cinematic darkens it, so the text stays readable. To replace it, tap **Edit** on the photo in the library.

### Settings

<p align="center"><img src="docs/images/settings.webp" width="100%" alt="The settings panel, with the look and the permissions on the left, app order and news on the right"></p>

The look, the permissions and the language are on the left, app order and news on the right. The side bar stays in sight, and its buttons still work.

### Going back to your launcher

Tap **Back to your launcher** in the settings. Cinematic stops being the Home and the launcher you had before opens. If you have more than one, Android asks which.

Cinematic stays installed with its history and settings. The next time you open it, it asks which Home you want to use. On Xiaomi tablets you don’t have to turn the accessibility service on again.

### Language

Cinematic follows the tablet’s language. If the tablet uses one that isn’t among the five, the interface is in English. To pick one yourself, use **App language** in Cinematic’s settings, or the app’s language page in Android’s settings.

The 12 or 24-hour clock and the temperature unit follow the tablet’s settings.

## In italiano

Cinematic è un launcher Android per tablet, pensato per chi il tablet lo usa soprattutto per guardare film e serie. Funziona sui tablet con Android 13 o successivo, solo in orizzontale. È disegnato su un Redmi Pad 2 Pro.

Nella home trovi le tue app in una riga di card e le ore di visione del mese giorno per giorno. In alto scegli cosa vedere: poche righe con meteo, serie appena uscite e notizie di cinema, la locandina della serie del momento, oppure Google News e le previsioni. Con uno swipe verso l’alto si apre l’elenco di tutte le app. Gli sfondi animati sono otto e cambiano con l’ora e con l’app in primo piano. Al loro posto puoi mettere una tua foto.

La prima volta che apri Cinematic ti chiede come vuoi la parte alta, la parte bassa, lo sfondo e il cassetto delle app. Sono quattro scelte che ritrovi nelle impostazioni.

L’interfaccia segue la lingua del tablet, e dalle impostazioni puoi sceglierne un’altra fra italiano, inglese, romeno, francese e spagnolo. Le notizie possono arrivare nella lingua dell’app, in un’altra a tua scelta fra 44 o in entrambe.

Per installarlo, scarica l’APK dall’[ultima release](https://github.com/thevladdo/cinematic-launcher/releases/latest) sul tablet, aprilo e attiva le autorizzazioni dalle impostazioni di Cinematic. Sono tutte facoltative.

Per arrivare su Cinematic quando torni alla Home, tocca **Home predefinita** nelle impostazioni e scegli Cinematic.

Sui tablet Xiaomi si fa in un altro modo. Lascia predefinito il launcher di Xiaomi, altrimenti le gesture di sistema si disattivano, e accendi il servizio di accessibilità **Cinematic: Home con le gesture**. Se Android lo blocca, apri la pagina di Cinematic nell’elenco delle app del tablet, tocca il menu con i tre puntini e consenti le impostazioni con limitazioni. Poi riprova.

Per tornare al launcher che avevi, tocca **Torna al tuo launcher** nelle impostazioni. Quando riapri Cinematic, ti viene chiesto quale Home vuoi usare.

Puoi usarlo gratis per scopi personali e non commerciali, e modificarlo per te. Non puoi venderlo né ridistribuirlo: per farlo conoscere, manda il link a questa pagina. Le regole complete sono nella sezione [License](#license).

## Privacy

There is no account, no analytics and no server of its own. Viewing hours, settings and news preferences stay in the app’s storage on the tablet. If Android backup is on, it can include the hours, the settings and the background photo, but not the news preferences.

If you use a photo as the background, Android only gives Cinematic the one you pick. The app keeps a copy in its own storage.

To work, the app contacts these services:

| Service | What it receives |
| --- | --- |
| Google News | Requests for the news feeds you chose, with their language and country |
| News sites | A request for each article shown, to get its picture |
| Open-Meteo | Your approximate position, rounded to two decimals (about 1 km) |
| Android’s geocoder | Your approximate position, to get the name of the town |
| TVmaze | Requests for the calendar of new episodes and for the series pictures |

The accessibility service only receives window changes from Xiaomi’s launcher. It can’t read what’s on the screen.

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
./gradlew :app:assembleRelease
```

The APK ends up in `app/build/outputs/apk/release/`. It’s signed with the debug key of the computer that builds it, and Android only updates an app when the key matches. To move from a published APK to one you built, you have to uninstall the first, which also deletes the history.

To publish a version, attach the APK to a GitHub release and name it `Cinematic.apk`. The download button always points to the file with that name in the latest release.

### Project layout

The code is in `app/src/main/java/cinematic/launcher/`.

| Path | Contents |
| --- | --- |
| `MainActivity.kt`, `Model.kt` | Startup, home screen state, opening apps |
| `HomeRedirectService.kt` | The accessibility service for HyperOS |
| `data/` | Viewing hours, news, news preferences, new series, weather, pictures |
| `ui/` | The interface in Jetpack Compose, one file per part |
| `ui/Background.kt`, `ui/Shaders.kt` | The backgrounds, eight AGSL shaders |
| `ui/Look.kt`, `ui/Studio.kt` | What can be chosen about the look, and the screens to choose it |

The texts are in `app/src/main/res/values/strings.xml`, with one `values-…` folder for each other language.

The interface is laid out on a 1920×1200 canvas. `MainActivity` sets the density to fit the screen, so `1.dp` is one unit of that canvas.

### Tests

```bash
./gradlew :app:testDebugUnitTest
```

They run on the computer with Robolectric, no tablet or emulator needed. They cover how hours are counted, news selection, saved data and the main screens, including a check that no label is cut off in any of the five languages. The first run downloads Robolectric’s Android libraries.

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
