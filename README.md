# Minimal Keyboard Proper

> **This is a modified version of [Minimal SymLayer Keyboard](https://github.com/rickybrent/minimal-symlayer-keyboard) by rickybrent, which is itself a fork of [TitanPocketKeyboard](https://github.com/oin/titanpocketkeyboard) by oin.**
> The keyboard and most of its code are their work and that of their contributors, see [Credits](#credits). What was changed in this version is listed under [What was changed](#what-was-changed-in-this-version). It is released under the same licence, the GNU General Public License v3.

`Minimal Keyboard Proper` is an Android input method for the Minimal Phone MP01. It does not contain a virtual keyboard but adds a SYM layer for physical keys.

The project is a fork of the excellent [TitanPocketKeyboard by oin](https://github.com/oin/titanpocketkeyboard), by way of rickybrent's Minimal SymLayer Keyboard, and has no relation to Lersi's [Minimal Phone Keyboard](https://github.com/lersi/minimal_phone_keyboard) or the keyboard that shipped with the Minimal Phone.

This version adds a toolbar with word suggestions that learn how you write, stronger auto-correct, grammar fixes, auto-space, text shortcuts, an emoji picker, a clipboard history, voice typing, and a map of symbols, in the style of a BlackBerry keyboard, that opens when you tap `Sym`, and it has special handling for the MP01's unique keys and e-ink display.

**Download:** the [latest release](https://github.com/Madmaxx636/Minimal-Phone-Keyboard-Proper/releases/latest) has four APKs, two language sets that each come with or without automatic updates (see [Installation](#installation)), and the [website](https://madmaxx636.github.io/Minimal-Phone-Keyboard-Proper/) has the checksums.


## Key Features of this Fork

This fork builds upon the original's solid foundation with several new features and improvements, primarily for the Minimal Phone MP01:

* **Keyboard-Focused Emoji Picker**: A searchable emoji filter accessed by tapping the Emoji/0 key.
* **Clipboard History**: A clipboard manager with search and pinning, accessed via Emoji/0 + V.
    * Records everything copied from the moment the keyboard starts, not only after the clipboard view was first opened.
    * A clear button removes everything that is not pinned.
    * Settings for the history size and for forgetting items after an hour, a day or a week.
    * Items that apps mark as sensitive (such as passwords copied from a password manager) are skipped on Android 13 and later.
* **Emoji Skin Tone**: Pick a skin tone in the settings and the emoji picker shows only that tone instead of listing every variant. Searching for "skin tone" still finds all variants.
* **Toolbar**: An optional strip above the keyboard (Settings > Show toolbar) with buttons for the emoji picker, clipboard history and voice typing, word suggestions, and an icon for every active modifier (Shift, Alt, Ctrl, Meta, Sym and Caps, and in the All languages version the Cyrillic and Korean layers). While the toolbar is showing, Back hides it first, as with any keyboard, and the next Back goes to the app.
* **Word Suggestions, Habits and Auto-correct**: The toolbar always has something to offer, whether or not you are in the middle of a word, and it learns how you write.
    * **While typing a word** it completes it, from the words you use and then from a built-in list of common words, as many as could be reliably sourced for the language (140,000 to 162,000 words, turn that off if you mostly type in a way that does not suit a dictionary). `Dictionary language` in the settings picks whether that list, and the built-in spell checker used when none is turned on in Android's settings, is English, Spanish or French. Once a word is finished it suggests what could follow it.
    * **In an empty field, or after `.` `?` `!` or a new line**, it offers words to start a sentence: the ones you start yours with, then common ones like "I", "The" or "Thanks". **After a space** it predicts the next word from the last two words you typed, then from the last one, then from built-in guesses (see `next_words.txt`), so the slots are never empty.
    * **It learns your habits**: the words you use, which word follows which (including two-word phrases), how you start sentences, how you capitalize ("iPhone", "lol") and the corrections you make. What you do lately counts for more than what you did long ago. All of it is stored only on the device (and left out of backups), never from password fields or fields that ask for no personalized learning, and can be turned off in the settings.
    * **Auto-correct** (`Fix typos automatically`: Off, Low, Medium or High) fixes a misspelled word when you type a space or punctuation after it, or press Enter. The best guess is picked from three sources at once: the spell checker chosen in Android's settings, the built-in common words, and the words you use. Each candidate is weighed like a good keyboard does: how easy the slip is to make (a key next to the right one, two swapped letters, a doubled letter, a vowel for a vowel, the silent *h* of "wich") against how common the word is and whether it fits the word before. Low only fixes a single slip (a wrong, missing, extra or swapped letter), Medium up to two, and High reaches further and also dares a wrong first letter. It leaves alone words you have used before, names in the middle of a sentence, ALL CAPS, slang like "lol", "omg" and "idk", laughter, words stretched on purpose ("sooo"), handles and addresses, and it is off in the Cyrillic and Korean layers. **Backspace right after a fix puts your word back** and it won't be fixed again. A correction you choose (or keep) twice becomes a habit and is applied even where the spell checker has no opinion.
    * **Fix the last word when I press Enter**: a word is normally only fixed once something is typed after it, which never happens to the last word of a message. With this on (the default), the word before the cursor is fixed just before Enter is sent, and when something was changed Enter is sent again straight after the fix, so it goes out corrected.
    * **Space after punctuation** (default on): a full stop, comma, question mark, exclamation mark or semicolon typed straight into the next word gets its space (`hello.world` → `hello. world`, `yes,please` → `yes, please`), and the next sentence gets its capital. Web addresses (`example.com`, `www.…`), file names (`notes.txt`), e-mail addresses, numbers (`3.14`), abbreviations (`e.g`, `U.S.A`) and ellipses are left alone.
    * **Split words that ran together** (default on): a word that is not a word but is made of common ones is split: `lovehahaha` → `love hahaha`, `goodmorning` → `good morning`, `ihave` → `I have`, `iloveyou` → `I love you`. Laughter (`haha`, `hehe`, `lol`, `lmao`) counts as a word. A typo that only looks like two words (`diffrent`) is spelled, not split, and brands like `facebook` and `youtube` are left alone.
    * **Shortcuts and my words** (in the settings): one per line, `omw = on my way` expands when you type a space after it (and keeps your capital: `Omw` → `On my way`), and a word on a line of its own (`Kubernetes`) is never fixed and is suggested as you type it.
    * **Grammar and punctuation** (`Fix grammar and punctuation`: Off, Basic or Full) fixes patterns that are hardly ever right as typed, with the same Backspace-to-undo. **Basic** fixes a lowercase "i", a missing apostrophe ("dont", "shouldve"), "a apple", "could of", "alot" and a doubled "the", puts a capital on the first word of a sentence and on days, months, languages, places and brands ("monday", "london", "iphone" → "iPhone"), fixes a caps lock slip ("hELLO", "THe"), and takes the space away from before a comma, full stop, question mark or exclamation mark. **Full** also chooses between *their*, *there* and *they're* ("there car" → "their car", "their is" → "there is", "their going" → "they're going"), *your*/*you're*, *its*/*it's*, *to*/*too* ("me to." → "me too."), *then*/*than*, *lose*/*loose*, *whose*/*who's*, *affect*/*effect*, *weather*/*whether* and *were*/*we're*/*where* ("were going" at the start of a sentence, "they where"), and fixes "he don't", "they was", "I has", "I have went", "I could've wrote" and "suppose to". This is a set of rules, not a language model: it only looks at the words you have typed before, never at what comes after, so it acts only where a pattern is almost never right ("Does he have" is left alone), and it will miss plenty of mistakes.
    * Corrections come from the spell checker chosen in Android's `Settings` > `System` > `Languages & input` > `Spell checker`. If none is turned on there, the built-in list of common words stands in for it and fixes only the obvious typos, one letter off a common word. `Test the spell checker` in the settings shows what the spell checker answers for a few misspelled words (and one that is two words run together) and what auto-correct would do about them.
    * When a word looks like a typo, the first suggestion is the word as typed in quotes. Tap it to keep your spelling and stop it being flagged.
    * Tap a suggestion to use it, or hold Emoji/0 and press `F`, `G` or `H` for the first, second or third suggestion.
    * **To forget something**, hold a suggestion in the toolbar (a word you don't want, or a prediction that keeps coming up), or use `Manage learned words` in the settings to search everything that was learned and forget words and corrections one at a time. The built-in words can't be forgotten that way.
    * To give it a head start, use `Import text to learn from` in the settings with a text file of your own writing (notes, exported chats, emails) or a book. The list of common words is derived from [FrequencyWords](https://github.com/hermitdave/FrequencyWords) by Hermit Dave (CC BY-SA 4.0), see `About` > `Third-Party Licenses`.
* **Voice Typing**: The Mic/Period key, and the toolbar's microphone button, switch to Google voice typing when it is turned on as a keyboard (`Manage keyboards`). Otherwise the system speech dialog (from the Google app) is shown and what you say is typed in afterwards. The settings can prefer any other voice keyboard, or always use the speech dialog.
* **Sym-Layer View**: open the emoji picker and tap its Sym button for a grid of the Sym layer, which you can tap. For the symbols that a tap of `Sym` types, see the next item.
* **Numbers where numbers go** (`Numbers in number fields and calculators`, on by default): in number, phone and date fields and in calculator apps, the keys type their numbers without `Alt`, and no letters. `W E R`, `S D F` and `Z X C` are 1 to 9 and the Emoji/0 key is 0, along with the signs that make sense there (such as `+ - * # , ;`), with `N` giving `/` in a calculator or a date. A calculator is recognised by the name of its app, and a text field in it (a search box) types letters as usual. Holding `Sym`, and tapping it for the symbol map, work as everywhere.
* **Map of symbols**: tap `Sym` and a map of the symbols opens, laid out like the phone with one big symbol on each key and a small letter, in the style of the BlackBerry symbol keyboard. There are two pages: numbers and punctuation, then other symbols, with the dollar sign on the key after M on both. Press a key and it types what is on it, and then `Sym` turns off. Tap `Sym` again for the next page, and the tap after the last page closes it, or tap `Alt` to turn to the other page, as the page key of a BlackBerry does. Back closes it too, and so does any key that has nothing on the page. Holding `Sym` instead is the layer of the cursor and editing keys, for as long as it is held. The map shows exactly the symbols the keys type, from the same table, and it can be turned off under `Additional characters` in the settings.
* **Advanced Key Support for MP01**: Added support for the Minimal Phone's key layout, adding additional functionality over the factory keyboard:
    * **Three-Way Modifier Keys**: The Mic/Period and Emoji/0 keys act as multi-function modifiers:
        * **Mic/Period Key**:
            * **Tap**: Inserts a period (.), or > when Shift is held.
            * **Hold + Key**: Acts as a Ctrl modifier for keyboard shortcuts (e.g., Hold Mic/Period + C for Copy).
            * **Long Press & Release**: Invokes the voice-to-text input (also triggered by Alt + Mic/Period).
        * **Emoji/0 Key**:
            * **Tap**: Opens the emoji picker.
            * **Hold + Key**: Acts as a special function modifier (like the Meta/Win/Command key). For example, Emoji + V opens the clipboard history viewer.
            * **Long Press & Release**: Inserts a 0 (also triggered by pressing while holding Alt).
* **Sym layer updated for the MP01**: The keys on the sym layer have been updated and changed to avoid duplicating any of the alt-keys already available, and to make it possible to enter certain common keys missing from the MP01's alt layer (such as parenthesis.)

This is the **All languages** version. Accented characters by multipress, from the original project, are kept for all of its languages, and so are the Cyrillic layer and Korean input (see [Additional Characters (Multipress)](#additional-characters-multipress)). The limited version, the `main` branch, has French and Spanish only.


## Installation

There are two versions, from the same source, with the same settings and everything you have learned:

* **Minimal Keyboard Proper**: accented characters for English (none needed), Spanish and French.
* **Minimal Keyboard Proper, All languages**: everything the original project had, the accent templates for German, Portuguese, Hungarian, Polish, Scandinavian languages, Romanian, Lithuanian and more, a Cyrillic layer and Korean input.

Each comes two ways:

| | Updated by you | Updates itself |
|---|---|---|
| English, Spanish, French | `Minimal-Keyboard-Proper.apk` | `Minimal-Keyboard-Proper-AutoUpdate.apk` |
| All languages | `Minimal-Keyboard-Proper-All-Languages.apk` | `Minimal-Keyboard-Proper-All-Languages-AutoUpdate.apk` |

* **Updated by you** never goes online: it has no internet permission. To update, download the newer APK and install it over the old one.
* **Updates itself** asks GitHub once a day whether there is a newer version, downloads it, checks it and installs it while the screen is off. It has the internet permission for this and uses it for nothing else, so nothing you type is sent. After installing it, open its settings and tap `Allow installing updates` under `Updates`, once. Automatic updates can be switched off there too. Android may still ask you to confirm an update, and then a notification says so.

All four are the same keyboard. You can change from one to another by installing it over the one you have, and your settings and learned words stay.

1. Download the APK of the version you want from the [latest release](https://github.com/Madmaxx636/Minimal-Phone-Keyboard-Proper/releases/latest). The site at [madmaxx636.github.io/Minimal-Phone-Keyboard-Proper](https://madmaxx636.github.io/Minimal-Phone-Keyboard-Proper/) has the checksums.
2. Install the APK on your Minimal Phone MP01. To change version later, install the other APK over it.
3. Go to `Settings` > `System` > `Languages & input` > `Virtual keyboard` > `Manage keyboards` and enable `Minimal Keyboard Proper` (or `Minimal Keyboard Proper (All languages)`).
4. Select it as your default input method.
5. Open its settings and turn on `Show toolbar` for suggestions and the emoji, clipboard and voice buttons.

The source of the limited version is the `main` branch, and of this all languages version the `all-languages` branch.


## Settings at a glance

Every setting has a description in the settings screen. The groups are:

* **Updates** (only in the versions that update themselves): automatic updates, allowing the install, and checking now.
* **General**: auto-capitalize, and a period with double-space.
* **Auto-correct**: how readily typos are fixed (Off, Low, Medium, High), and a button that tests the spell checker.
* **Grammar and punctuation**: Off, Basic or Full.
* **Auto-space and shortcuts**: a space after punctuation, splitting words that ran together, fixing the last word on Enter, and your shortcuts and words.
* **Toolbar**: the toolbar, word suggestions, the common words and which language they are in, learning, and managing, importing and clearing what was learned.
* **Special keys**: what the Mic/Period and Emoji/0 keys do on a tap, a long press and a hold.
* **Emoji**, **Clipboard history** and **Voice input**.
* **Additional characters**: the map of symbols when `Sym` is tapped, accented characters (with the accents to use, vowels only, and ligatures), and in the All languages version the Cyrillic layer and Korean input.
* **Timing**, three times in milliseconds that decide how a key press is read. **Multipress threshold** is how soon a second press of the same key, or a hold, still counts: it is the window for the double-space period, for holding a key for its alternate character, and for the long press of Mic/Period and Emoji/0. **Modifier lock threshold** is how soon after letting go of Shift or Alt you must press it again to lock it, and for Sym the line between a tap and a hold. **Modifier long press threshold** is how long Shift or Alt can be held and still count as a tap that applies to the next key only.
* **Other**: reset to defaults, and About.


## Core Features from the original project

* **Full Keyboard Layout** with all keys and symbols.
* No space taken on the screen.
* Long press for alternate characters (see list below).
* **Keyboard Navigation**: simulate arrow keys and home/end/page up/page down keys, using the `sym` modifier - especially useful with an e-ink screen.
* Lock modifier keys by double-tapping them, while a single tap will only have effect for the next key press. A double tap locks at the start of a sentence too, and a letter typed between the two taps starts over.
* See modifier key state in the status bar.
* Auto-capitalization of the first letter of a sentence.
* Two spaces after a period automatically replaced by a period and a space.

## `sym` modifier map and `emoji` shortcuts

Using the `sym` modifier, you can access more keys and symbols.
For instance, you can use `WASD` to navigate in text.

`sym` modifiers are marked in red; `emoji` modifiers are colored blue (some `emoji` modifiers are not yet implemented):

![`sym` modifier map MP01](readme-symbehavior-mp01.png)

The Cut/Copy/Paste actions are only available when no modifier is pressed.

## Keyboard Layout

The layouts below are from the original project. **Note that the Sym-layer mapping and some long-press characters have been changed in this fork to better suit the Minimal Phone MP01.** The map of symbols (tap `Sym`) shows what a tap of `Sym` types, and the Sym-Layer View in the emoji picker shows what holding it does.


### Additional Characters (Multipress)

You can enable multipress and select a language-specific template for characters accessed via multiple quick presses.


#### French

| Key | Multipress |
| --- | --- |
| `a` | `à`, `â`, `æ` |
| `e` | `é`, `è`, `ê`, `ë` |
| `i` | `î`, `ï` |
| `o` | `ô`, `œ` |
| `u` | `ù`, `û`, `ü` |
| `y` | `ÿ` |
| `c` | `ç` |

#### Spanish

| Key | Multipress |
| --- | --- |
| `a` | `á` |
| `e` | `é` |
| `i` | `í` |
| `o` | `ó` |
| `u` | `ú` |

#### German

| Key | Multipress |
| --- | --- |
| `a` | `ä` |
| `o` | `ö` |
| `u` | `ü` |
| `s` | `ß` |

#### Portuguese

| Key | Multipress |
| --- | --- |
| `a` | `á`, `â`, `à`, `ã` |
| `e` | `é`, `ê` |
| `i` | `í` |
| `o` | `ó`, `ô`, `õ` |
| `u` | `ú` |
| `c` | `ç` |

#### Hungarian-German

| Key | Multipress |
|---|---|
| `a` | `á`, `ä` |
| `e` | `é` |
| `i` | `í` |
| `o` | `ó`, `ö`, `ő` |
| `u` | `ú`, `ü`, `ű` |
| `s` | `ß` |

#### Polish

| Key | Multipress |
|---|---|
| `a` | `ą` |
| `e` | `ę` |
| `l` | `ł` |
| `o` | `ó` |
| `c` | `ć` |
| `n` | `ń` |
| `s` | `ś` |
| `z` | `ż` |
| `x` | `ź` |

#### Danish-Norwegian

| Key | Multipress |
|-----| --- |
| `a` | `å`, `æ` |
| `o` | `ø`, `ö` |
| `s` | `ß` |

#### Swedish-Finnish

| Key | Multipress    |
| --- |---------------|
| `a` | `ä`, `å`, `æ` |
| `o` | `ö`, `ø`,     |
| `s` | `ß`           |

#### French + ES/DE/PT (default)

| Key | Multipress |
| --- | --- |
| `a` | `à`, `â`, `á`, `ä`, `ã` |
| `e` | `é`, `è`, `ê`, `ë` |
| `i` | `î`, `í`, `ï`, `ì` |
| `o` | `ô`, `ó`, `ò`, `ö`, `õ` |
| `u` | `ù`, `û`, `ú`, `ü` |
| `c` | `ç` |

#### Romanian

| Key | Multipress |
|---|---|
| `a` | `ă`, `â` |
| `i` | `î` |
| `s` | `ș` |
| `t` | `ț` |

#### áàâäã

| Key | Multipress |
| --- | --- |
| `a` | `á`, `à`, `â`, `ä`, `ã` |
| `e` | `é`, `è`, `ê`, `ë`, `ẽ` |
| `i` | `í`, `ì`, `î`, `ï`, `ĩ` |
| `o` | `ó`, `ò`, `ô`, `ö`, `õ` |
| `u` | `ú`, `ù`, `û`, `ü`, `ũ` |

#### àáâäã

| Key | Multipress |
| --- | --- |
| `a` | `à`, `á`, `â`, `ä`, `ã` |
| `e` | `è`, `é`, `ê`, `ë`, `ẽ` |
| `i` | `ì`, `í`, `î`, `ï`, `ĩ` |
| `o` | `ò`, `ó`, `ô`, `ö`, `õ` |
| `u` | `ù`, `ú`, `û`, `ü`, `ũ` |

#### Ligatures

| Key  | Multipress   |
|------|--------------|
| `ae` | `æ` |
| `oe` | `œ`     |

#### Cyrillic Layer

A set of [Cyrillic Layers](readme-symbehavior-mp01-cyrillic.png) based on the Gemini PDA layout can enabled and set up to toggle by long-pressing right shift or pressing right shift + space.

#### Korean Input

Alternatively, [Korean input](readme-symbehavior-mp01-korean.png) can also be enabled and set up to toggle by long-pressing right shift or pressing right shift + space.

This is the **All languages** version, which keeps everything the original project had. The limited version (the `main` branch) only has French and Spanish.

Two other switches of the original settings are gone from both versions and their behaviour is fixed: the phone's own alt key map is always replaced by this keyboard's, and the Sym layer's navigation keys always use the default layout.

### Additional Characters (after Long Press)

Hold a key and it gives the character that `Alt` and the key type (the second column). Press it again and it gives the next one in the third column, and again for the one after that.

| Key | Long press | Then press again |
| --- | --- | --- |
| **`q`** | `&` | `°` |
| **`w`** | `1` | `&`, `↑` |
| **`e`** | `2` | `€`, `∃` |
| **`r`** | `3` | `®` |
| **`t`** | `_` | `[`, `{`, `<`, `≤`, `†`, `™` |
| **`y`** | `-` | `]`, `}`, `>`, `≥` |
| **`u`** | `+` | `—`, `–`, `∪` |
| **`i`** | `!` | `\|` |
| **`o`** | `#` | `\`, `œ`, `º`, `÷` |
| **`p`** | `$` | `;`, `¶` |
| **`a`** | `@` | `æ`, `ª`, `←` |
| **`s`** | `4` | `ß`, `§`, `↓` |
| **`d`** | `5` | `∂`, `→`, `⇒` |
| **`f`** | `6` | `^` |
| **`g`** | `=` | `•`, `·` |
| **`h`** | `:` | `²`, `♯` |
| **`j`** | `;` | `=`, `≠`, `≈`, `±` |
| **`k`** | `'` | `%`, `‰`, `‱` |
| **`l`** | `"` | `` ` `` |
| **`z`** | `7` | `¡`, `‽` |
| **`x`** | `8` | `×`, `χ` |
| **`c`** | `9` | `ç`, `©`, `¢`, `⊂`, `⊄`, `⊃`, `⊅` |
| **`v`** | `*` | `∀`, `√` |
| **`b`** | `%` | `…`, `ß`, `∫`, `♭` |
| **`n`** | `?` | `ñ`, `¬`, `∩` |
| **`m`** | `,` | `$`, `€`, `£`, `¿` |
| **` ` (space bar)** |  | `⇥` |

## Voice Input

Toggling voice input will switch to a voice-input IME if one is installed and enabled, e.g. Google Voice Input (added with [Gboard](https://play.google.com/store/apps/details?id=com.google.android.inputmethod.latin)) or [Whisper Plus](https://github.com/woheller69/whisperIMEplus).

## Customizing and contributing

Feel free to adjust the layout to your needs by modifying the code and building your own version. If you think your changes could be useful to others, please consider contributing them back to this project, the original project, or by making a public fork.

`./gradlew assembleManualRelease` builds the keyboard without the updater, and `assembleAutoRelease` the one that updates itself. `tools/release.sh <folder>` builds every file of a release from the `main` and `all-languages` branches, including the `update.json` that installed copies read to find new versions. A version you build yourself is signed with your own key, so it cannot update the published one or be updated by it.


## Credits

Everything here is built on the work of other people, and full credit goes to them:

* **[oin](https://github.com/oin)**, author of [TitanPocketKeyboard](https://github.com/oin/titanpocketkeyboard), the keyboard that all of this is based on. The core features listed under "Core Features from the original project" above, such as the modifier keys, the sym layer, multipress accents and auto-capitalization, come from that project.
* **[rickybrent](https://github.com/rickybrent)**, author of [Minimal SymLayer Keyboard](https://github.com/rickybrent/minimal-symlayer-keyboard), the fork for the Minimal Phone MP01 that this version is a modification of. It added the emoji picker, the clipboard history, the sym layer preview, the special handling of the MP01's keys, and much more.
* **[meldavy](https://github.com/meldavy)** and **[csaba-craft](https://github.com/csaba-craft)**, who contributed to Minimal SymLayer Keyboard, and **Mantas Norvaisa** (the Lithuanian multipress mapping) and **danser** (Cyrillic layout layer support with Alt+key combinations), whose changes are in its history.

Data and artwork used in this version:

* The emoji list is from [Mange/emoji-data](https://github.com/Mange/emoji-data), under the Unicode licence.
* The icons are [Material Icons and Symbols](https://fonts.google.com/icons) by Google, under the Apache License 2.0.
* The built-in lists of common words (English 162,070, Spanish 161,917, French 140,112) are derived from [FrequencyWords](https://github.com/hermitdave/FrequencyWords) by Hermit Dave (2018), which was made from the OpenSubtitles 2018 corpus (distributed by [OPUS](https://opus.nlpl.eu/)), under the [Creative Commons Attribution-ShareAlike 4.0 licence](https://creativecommons.org/licenses/by-sa/4.0/). They were cut down and cleaned up, see `app/src/main/res/raw/license_common_words_en.txt` (and `_es`, `_fr`).

This project has no connection to Lersi's [Minimal Phone Keyboard](https://github.com/lersi/minimal_phone_keyboard).


## What was changed in this version

Modified in September 2026 from Minimal SymLayer Keyboard. The changes are:

* The app is renamed Minimal Keyboard Proper.
* An optional toolbar with quick actions, word suggestions and an icon for every active modifier.
* Word suggestions that are always populated (sentence starters, next words from your last two words, built-in guesses), learning of your habits (words, phrases, sentence starters, capitalization and corrections), auto-correct with three strengths and undo, forgetting learned words one at a time, and a text import to teach it.
* Grammar and punctuation fixes as you type, from a set of rules (their/there/they're, your/you're, its/it's, to/too, then/than, were/we're/where, a/an, capital I, capitals for sentences and names, apostrophes, verb forms after "have" and more), at two strengths, with undo.
* A stronger auto-correct that weighs the spell checker's suggestions, the common words and your own words by how likely each slip is and how common each word is, fixes the last word when Enter is pressed, and leaves slang, laughter and stretched words alone.
* Auto-space: a space after punctuation typed into the next word, and words that ran together split apart (`lovehahaha` → `love hahaha`).
* Text shortcuts and a personal word list (`omw = on my way`).
* A map of symbols that opens when `Sym` is tapped, in the style of the BlackBerry symbol keyboard: a page of numbers and punctuation and a page of other symbols, with one big symbol on each key, which the next key then types. Each tap of `Sym` turns the page, and holding `Sym` is still the layer of the cursor and editing keys.
* Voice typing through Google voice typing, or the system speech dialog when it is not turned on.
* Emoji picker: a skin tone setting, and duplicate emoji removed.
* Clipboard history: records from when the keyboard starts, a clear button, a size limit, expiry, skipping sensitive items, and a fix for removing pinned items.
* This All languages version keeps the original's accents for all its languages, the Cyrillic layer and Korean input (the `main` branch is limited to Spanish and French). The switches for the alt key map override and the right handed navigation cluster were removed. Support for other keyboards than the MP01 was removed. The timing settings now say in detail what each one does.
* Numbers typed without `Alt` in number fields and calculators.
* A second build of each version that updates itself from the GitHub releases.
* Tests for the new code.

The original project's own history and authors are on its GitHub page, linked under [Credits](#credits).


## Licence

Like the projects it is based on, this is free software under the [GNU General Public License v3](LICENSE): you may use, study, change and share it under the terms of that licence, and anyone who receives the app is entitled to its source code. The lists of common words (`app/src/main/res/raw/common_words_en.txt`, `_es.txt`, `_fr.txt`) are under CC BY-SA 4.0, as described above.
