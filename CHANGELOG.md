# Changelog

## [4.3]
- Added independent keypad font-size sliders for numeric keys and operator/function keys (12sp–200sp).
- Added an HSV color wheel with a separate brightness control and HEX input validation (#RRGGBB / #AARRGGBB).
- Added per-key text colors for every keypad key, plus four reusable color slots (tap to apply, long-press to save).
- Moved display preferences to SharedPreferences `CalcPrefs`; existing display preferences are migrated from `catatan_prefs` on first launch. Note content remains in `catatan_prefs`.
- Preserved the existing calculator, note editor, widget layout, and prior display settings.

## [4.2]
- Updated keypad layout grid to 5 columns x 4 rows matching visual specification:
  - Row 1: 7 | 8 | 9 | Backspace | Enter
  - Row 2: 4 | 5 | 6 | * | /
  - Row 3: 1 | 2 | 3 | + | -
  - Row 4: 0 | 00 | . | Left Arrow | Right Arrow
- Added dynamic background color settings in SettingsActivity:
  - Keypad Left Color (Numbers)
  - Keypad Right Color (Operators/Controls)
- Fully backward compatible with Calc engine, line cache, and GitHub Actions build workflow.
