#!/usr/bin/env python3
"""What each screen is supposed to show.

Shared by `shots.py` (wait for it before capturing) and `verify_chrome.py` (assert it afterwards), so the
two scripts cannot drift. Screens whose content depends on the database accept several markers: the empty
state only shows while there is no saved place / no trip, and a run that inherited favourites would
otherwise report a missing screen.
"""
SCREENS = ["01", "02A", "02B", "02C", "03", "04", "05", "06", "07", "08", "09", "10", "11",
           "12", "13", "14", "15", "16", "17", "18A", "18B", "18C", "19"]

MARKERS = {
    "01": "ARAHIN", "02A": "Rencanakan perjalananmu", "02B": "Temukan tempat", "02C": "Biar Arahin antar",
    "03": "Selamat datang di Arahin", "04": "Mau ke mana?", "05": "Tempat yang layak disinggahi",
    "06": "Rumah", "07": "Fasilitas", "08": "Mulai navigasi", "09": "Akhiri navigasi",
    "10": "Rentang waktu", "11": "Rencana perjalananmu", "12": "OpenStreetMap", "13": "Area tersedia",
    "14": "Favorit", "15": "ARAHIN KAMU", "16": "Riwayat perjalanan", "17": "PERJALANAN",
    "19": "Prediksi Bahan Bakar",
}

ALTERNATIVE_MARKERS = {
    "18A": ["offline", "Peta offline", "Tersedia offline"],
    "18B": ["Belum ada tempat tersimpan", "Favorit", "Tempat yang ingin kamu simpan"],
    "18C": ["Belum ada rencana perjalanan", "Riwayat perjalanan", "Setengah hari"],
}


def acceptable(screen):
    """Every marker that would prove this screen is on display."""
    return ALTERNATIVE_MARKERS.get(screen) or ([MARKERS[screen]] if screen in MARKERS else [])
