package cinematic.launcher.ui

import cinematic.launcher.R

/** The parts of the Home that can be chosen, each with a name and a line about it. */
enum class Top(val label: Int, val why: Int) {
    LINE(R.string.top_line, R.string.top_line_why), POSTER(R.string.top_poster, R.string.top_poster_why), PANELS(R.string.top_panels, R.string.top_panels_why)
}

enum class Bottom(val label: Int, val why: Int) {
    WAVE(R.string.bottom_wave, R.string.bottom_wave_why), SEATS(R.string.bottom_seats, R.string.bottom_seats_why),
    REEL(R.string.bottom_reel, R.string.bottom_reel_why), COLUMNS(R.string.bottom_columns, R.string.bottom_columns_why)
}

enum class Shelves(val label: Int, val why: Int) {
    CINEMA(R.string.shelves_cinema, R.string.shelves_cinema_why), CLASSIC(R.string.shelves_classic, R.string.shelves_classic_why)
}
