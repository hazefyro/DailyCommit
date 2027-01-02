# DailyCommit UI guide

Use [tokens.json](./tokens.json) for the target colors, type styles and dimensions of new screens. Use the same roles on Android, iOS, desktop and web. The screen examples below show how those roles fit together.

### Implementation status

The [shared color schemes](../../app/shared/src/commonMain/kotlin/dev/fyro/dailycommit/DailyCommitColors.kt), [typography scale](../../app/shared/src/commonMain/kotlin/dev/fyro/dailycommit/DailyCommitTypography.kt), [theme tokens](../../app/shared/src/commonMain/kotlin/dev/fyro/dailycommit/DailyCommitTheme.kt), [habit accents](../../app/shared/src/commonMain/kotlin/dev/fyro/dailycommit/components/HabitColors.kt), and [Lucide icon vectors](../../app/shared/src/commonMain/kotlin/dev/fyro/dailycommit/components/HabitIcons.kt) mirror the design tokens. Variable Geist fonts are bundled in `app/shared/src/commonMain/composeResources/font/`. Keep the Compose copies in sync when updating `tokens.json` or fonts here.

## Color

Choose a role first, then resolve it for the active theme. A habit keeps the same color key when the user changes themes.

| Role | True Black | White | Use |
| --- | --- | --- | --- |
| `canvas` | `#000000` | `#FFFFFF` | Page background |
| `surface` | `#111113` | `#FFFFFF` | Cards, sheets and popovers |
| `raised` | `#1C1C1F` | `#F5F5F7` | Inputs and grouped controls |
| `line` | `#28282C` | `#E1E2E6` | Decorative dividers |
| `indicator` | `#777881` | `#81838C` | Meaningful boundaries |
| `empty` | `#29292E` | `#E8EAEE` | Days without an entry, neutral badges and progress tracks |
| `text` | `#FAFAFB` | `#141417` | Titles, values and body copy |
| `muted` | `#BFC0CA` | `#484A54` | Dates, units and supporting labels |
| `primary` | `#FAFAFB` | `#141417` | Main action and selected layout |
| `onPrimary` | `#101012` | `#FFFFFF` | Text and icons on solid primary or habit fills |

### Habit accents

![The 24 habit accents with their keys, design names and hex values in both themes](./palette.svg)

The first column in each theme is the [HabitColor](../../core/src/commonMain/kotlin/dev/fyro/dailycommit/model/HabitColor.kt) key. The second is the swatch name used in the mockups. The mapping follows the picker order. For example, `SKY` maps to the cyan **Azure** swatch and `BLUE` maps to the blue **Sky** swatch. Keep the serialized key stable if a swatch is renamed.

- Use one accent for a habit's icon, progress, history and quick action.
- Place icons and partial calendar days on a 10% accent tint over the canvas, surface or raised background. Apply opacity to the background alone. Use the full accent or `text` for the label.
- Show a check or value for completed days and a value or short bar for partial days. Outline today even when complete. Future dates stay inactive.

### Contrast checks

Use the [WCAG 2.2 enhanced text contrast](https://www.w3.org/TR/WCAG22/#contrast-enhanced) target of **7:1** for neutral interface text in both themes and for habit accents in True Black. In White, habit accents target **4.5:1** ([WCAG AA](https://www.w3.org/TR/WCAG22/#contrast-minimum)) so colors stay vivid while keeping text and icons readable. Keep essential icons, state indicators and control boundaries at **3:1** or higher against adjacent colors under [non-text contrast](https://www.w3.org/TR/WCAG22/#non-text-contrast).

Use `onPrimary` on solid habit buttons. In True Black this gives dark text on a bright fill. In White it gives white text on a dark fill. Separate the selected swatch from its selection ring with a gap. Draw days without an entry in the contribution grid as pale `empty` squares, so days with an entry stand out in both themes.

The contrast tests in [HabitContrastTest.kt](../../app/shared/src/commonTest/kotlin/dev/fyro/dailycommit/components/HabitContrastTest.kt) check relative luminance and blend translucent colors over their target surfaces before testing. Review actual screens for focus, interaction states and custom backgrounds.

## Typography

Use [Geist](./fonts/Geist-Variable.ttf) for interface text and [Geist Mono](./fonts/GeistMono-Variable.ttf) for dates, counts and measurements. Both are upright variable fonts. The numbers below are size / line height in scalable text units. The JSON includes tracking and the complete type scale.

| Example | Family | Weight | Phone | Wide |
| --- | --- | ---: | ---: | ---: |
| Today | Geist | 700 | 34 / 40 | 42 / 48 |
| Habit card title | Geist | 600 | 17 / 22 | 22 / 27 |
| Input value | Geist | 400 | 15 / 21 | 15 / 21 |
| Quick action | Geist | 600 | 14 / 19 | 15 / 21 |
| Sunday, December 20 | Geist Mono | 500 | 13 / 22 | 14 / 22 |
| 5 / 8 glasses | Geist Mono | 500 | 12.5 / 18 | 15 / 22 |
| 73% | Geist Mono | 600 | 38 / 46 | 38 / 46 |

Keep the unit next to its value. Allow space for larger text and translated labels. If a long habit name needs truncation in a row, keep the full name available in details.

## Layout and interaction

Use logical dimensions for spacing and sizes. In Compose, use `dp` for geometry and `sp` for text.

| Element | Phone | Wide |
| --- | --- | --- |
| Page | Start with 16 inset | Center content up to 1064 wide |
| Contribution cards | 16 padding, 20 radius, 16 gap | 24 padding, 20 radius, 20 gap |
| Layout choice | Header button with a menu | Same |
| Week and Compact cards | 16 padding, 17 radius, 10 gap | 24 padding, 20 radius, 12 gap |
| Buttons | 44 high, 48 for the main form action | Same |
| Day entry | Bottom sheet | Popover beside the calendar |
| Habit form | Bottom sheet with a separate step for the icon and color | Same, centered |

Use a 1-unit border to separate cards from the canvas. Keep the three quick action labels aligned with a minimum button width of 82.

### Today header

The header holds three 44-unit buttons with 10-unit gaps and 22-unit icons. The layout and settings buttons are round. **New habit** has a 14-unit radius and the primary color, and shows its name on wide windows.

The icon of the layout button shows the current layout. It opens a menu 8 units below, aligned with the right edge of the header on phones and of the button on wide windows, that marks the current layout with a raised background and a check. Choosing a layout closes the menu. Tapping outside or going back closes it without a change. Hide the button while loading and when there are no habits. The settings button is always there.

### Settings

Settings stay up to 640 wide on every window. The back button names the page that opens next. Group rows that belong together on one card, 52 units high, with a 20-unit icon and a chevron when the row opens a page. A row that opens the browser has an arrow pointing up and right instead.

**Theme** offers **System**, **True Black** and **White**, and applies right away. The app remembers the theme and the Today layout. **Archived habits** lists the most recently archived habit first, with the date it was archived. **Restore** works right away and **Delete** asks first.

**Export data** and **Import data** open the file picker of the system. Before an import, a dialog says how many habits and entries it adds and updates. A message at the bottom tells the result. When a file cannot be used, it says why and that nothing was changed.

**Privacy** shows only on Android. **Lock the app** hides the app until the system confirms the owner with a fingerprint, a face, or the PIN, pattern or password of the device. Turning it on or off asks for the same. Without a screen lock on the device, a message at the bottom says to set one up first. While the lock is on, a second row opens **Auto-lock**, a page with the time the app stays open after the user left it: **Immediately**, 1, 5, 15 or 30 minutes, or 1 hour. A check marks the current one. See [App lock](#app-lock).

**Updates** shows only in apps that cannot update themselves. A row for a newer version comes first and opens the release page. **Check once a day** turns the automatic check on or off. **Check now** has no icon at its end, because it opens nothing, and a message at the bottom tells the result. The automatic check never shows a message, and Today never mentions a new version.

**About** shows the version, links to the developer, their website and the source code, and the licenses. When no browser can open a link, a message at the bottom shows the address.

### App lock

The app locks when the user comes back after the time chosen in **Auto-lock**, which is **Immediately** at first. It always locks when it starts, also after the system closed it in the background. The lock screen replaces everything, including open sheets and dialogs, and holds a 32-unit lock icon, a title, one sentence and **Unlock**, in the center. The question of the system opens on its own when the user comes back. **Unlock** opens it again after it was closed. After unlocking, the same screen is open as before, with its unsaved input.

The list of recent apps shows an empty picture once the user left the app. Android 12 and older then block screenshots as well. Widgets and reminders stay as they are, because the user chose to show those habits outside the app. Choosing the habit of a widget lists all habits, so that screen locks too.

### Contribution grid

The grid always fills the card. Start with 11-unit cells and 2.7-unit gaps on phones, or 13-unit cells and 2.5-unit gaps on wide cards, fit as many weeks as possible and then stretch the cells to the edges. The last column is the current week. Wide cards add month names above and weekday letters on the left.

| Mark | Meaning |
| --- | --- |
| Solid square | A day with an entry. Lower opacity means partial progress |
| Pale square | A past day without an entry, for every kind of habit. Weeks with a tinted column leave it out |
| Accent ring | Today, with a smaller square inside once there is an entry |
| Tinted column | A week in which a weekly habit reached its goal |

A week below its goal has no special mark. The stats below the grid repeat the same information as text:

| Frequency | Card | Week and Compact |
| --- | --- | --- |
| Daily | 12d streak, 21d best | 12 day streak, or today's amount |
| Weekly | 3w streak, 1 / 3 this week, 5w best | 3w streak, 1 / 3 this week |
| No goal | 4 times this month | 4 times this month |

Today's amount is under the habit name on phones and at the end of the stats on wide cards.

In **Week**, a small check appears on the habit badge once a weekly habit reaches its goal or a daily habit is done every day from Monday to Sunday. Habits without a goal never get the check. Weekly streaks start at 0w so the first completed week keeps the stats and days in place. Screen readers announce **Week complete** on the habit summary.

### Motion

Motion shows what changed and then stops. It never blocks a tap, and a new change starts over from the current state.

| Moment | Motion |
| --- | --- |
| A day gets an entry | Its square grows from the center, slightly over its size, in 240 ms. One more entry on the same day only bounces |
| The action turns into **Done** | Color, label and width change together in 200 ms. Week keeps the button wide enough for both labels so the days stay in place |
| A weekly goal is reached | After today's square, the column fills from Monday down in 350 ms and a ripple spreads from today over about five squares |
| A week is completed in Week | After the day pops, the check grows in place over 350 ms with the same ripple from today. Undo removes the check immediately |
| A daily habit completes 7, 14, 21 and so on days in a row | After today's square, the same ripple |
| An entry is removed | Today's square shrinks in 120 ms, without other effects |
| A stat changes | The number rolls to the new value in 200 ms, up when it grows and down when it drops |
| Another month is shown | The days slide in the direction of the change in 200 ms. The weekday names stay in place |
| Another period of the statistics is chosen | The selection slides to it in 220 ms. The chart comes in from the same side and its bars grow from the bottom, one after another, in 240 ms. The bars also grow when the chart is first seen |
| A habit, settings or a page of settings opens | It slides in from the right in 280 ms, and the screen below moves back by a quarter of its width and gets darker. Going back plays the reverse |
| The back gesture | The open screen follows the finger, and returns to its place when the gesture is cancelled |

Keep the ripple for these rare moments, so it stays a reward. Do not animate the grid when the app opens, scrolls or changes its layout. Saving an entry from Today also gives a light tick on devices that support it.

A screen or a month on its way out stays visible, but does not react to taps or keys and is hidden from screen readers.

Selecting a card opens habit details. Keep the quick action separate from the card tap target. Put **Edit** in the details header. Selecting a past day or today in the calendar or in Week opens that day's entry, and returning to Today preserves the selected layout and scroll position.

Press and hold a habit on Today to lift it, then drag it to a new place. This works in all three layouts, and dropping it saves the order for all of them. The lifted card has a stronger border, a raised background and a shadow. Dragging always needs an alternative: screen readers offer **Move up** and **Move down** on each habit, and Alt with the up and down arrows does the same on a keyboard.

The day entry shows the total of the day, **Clear**, **Set to goal** and the note. A yes/no habit has a done switch instead. Several notes of one day are joined with line breaks. **Save changes** replaces all entries of the day with one, and a total of zero clears the day together with its note. **Cancel** discards the draft. The quick action on Today adds an entry without opening the day. Once a count reaches its daily target, the action changes from **1** to **Done** and opens the day instead, so going over the target is always a choice.

For measured habits, **Log** opens a dialog with the habit badge, name, date and any amount already logged. It shares the amount stepper and optional note with the day entry. The main button uses the habit accent and adds the new amount to the day. **Undo latest entry** appears only when there is an entry to undo.

Habit details stay up to 640 wide on every window. Their stats and calendar follow the habit's frequency:

| Frequency | Stats | Days without an entry |
| --- | --- | --- |
| Daily | Today, streak and best in days | **Missed**, on a raised tile |
| Weekly | Today, days done this week, streak and best in weeks | A plain number |
| No goal | Today, times this month | A plain number |

Today and days before the habit started are never shown as missed.

The statistics card below the calendar appears with the first entry. It shows one period at a time: **30D**, **90D**, **1Y** or **All**. **1Y** is selected first and means the current month and the 11 before it. The main number depends on the frequency:

| Frequency | Title | Share of |
| --- | --- | --- |
| Daily | Daily consistency | Days with the goal met |
| Weekly | Weekly consistency | Whole weeks with the goal met |
| No goal | Activity rate | Days with the habit done |

Today and the current week count only once their goal is met. The week in which the habit started counts only when its goal is met, and a week cut off by the start of the period does not count. 0% and 100% appear only when they are exact.

A bar of the chart is 5 days for **30D**, 10 days for **90D** and a month for **1Y**. **All** uses months, quarters or years, whichever is the shortest that fits in 12 bars. For a daily habit, the `empty` part of a bar shows the missed days. The current bar has its number and label in the habit accent.

In the habit form, show an error right below its field and keep the focused field above the keyboard. For a new habit, typing the name suggests a matching icon until the user chooses one, and the color starts as a random one that no active habit uses. When all colors are in use, it can be any of them. The appearance picker scrolls icons inside a fixed-height grid above the three rows of color swatches, and the icon and color change only after **Done**. For an existing habit the form adds **Archive habit** and **Delete habit**. Changing its type keeps the target, the unit and all entries, and a yes/no habit starts with a target of 1, so its past days stay done. When the new type and target can change which past days count as done, a note below the type says so. Archiving offers **Undo** on Today. Deleting asks first, because the history disappears too. Every delete uses the same dialog, which names the habit and has the Coral accent on its main button.

### Reminders

The form offers a reminder on Android, in a raised group below the frequency. It is off by default. Turning it on adds a row with the time, which starts at 20:00 and opens a clock in a dialog. Turning it off and on again in the same form keeps the time. Times follow the 12 or 24 hour setting of the phone.

Ask for the notification permission only when the user turns on a reminder. When notifications are blocked, the switch stays on and the group says so, with a button that opens the system settings.

The notification has the habit name as its title and the solid habit badge as its large icon. The text is only today's progress:

| Habit | Text |
| --- | --- |
| Yes/no, or without a target | Not done yet today |
| Count or measure | 40 / 100 pages today |
| Weekly goal | 1 / 3 this week |

A reminder stays quiet when the goal of the day or the week is already met. A habit without a goal stays quiet after any entry of the day. Tapping a reminder opens the habit details. A reminder disappears once its habit is done, and at the end of the day.

### Widget

The Android home screen widget shows one habit and looks like its card on Today: icon, name, progress, the button for today and the contribution grid. It uses the same colors, shades and Geist, and follows the theme chosen in settings. On Android 12 and newer the system theme switches without the app running. Older versions switch with the next update of the widget.

![The smallest and the largest widget in White and True Black](./widget.png)

| Size | Content |
| --- | --- |
| Four columns, two rows | The whole card, with as many weeks as fit |
| Two columns, two rows | Icon and button, name, progress and a short grid |
| One row | Icon, name, progress, the last seven days and the button. Narrow widgets leave out the days, then the icon, and shorten the progress |

The button does the same as the quick action on Today. A habit with a measured amount opens its entry dialog, and a completed count opens the entries of today. A tap anywhere else opens the habit details.

The widget starts a new day shortly after midnight. When its habit is archived, a tap restores it. When the habit is deleted, a tap chooses another one.

### Icons and copy

Use the [habit icon catalog](../../core/src/commonMain/kotlin/dev/fyro/dailycommit/model/HabitIcon.kt) for Lucide names and categories. Start with a 24-unit view box, a 1.85-unit stroke and rounded ends. Use 18-unit action icons and 22-unit habit icons. Give icon-only buttons an accessible name.

Use short, sentence-case labels such as **New habit**, **Log pages** and **Set to goal**. State what happened and what the user can do next. Keep empty states brief.

## Screen references

| Week | Compact | Habit details |
| --- | --- | --- |
| ![Seven days with progress](./week.png) | ![One row per habit](./compact.png) | ![Monthly calendar and streaks](./habit-details.png) |

See the [empty dashboard](./empty-state.png), [habit editor](./edit-habit.png), [icon and color picker](./habit-picker.png), [web and iOS](./web-ios.png) and [desktop and Android](./desktop-android.png) for additional examples. Screenshots capture individual revisions. Use the tokens for exact values.

## Updating the guide

1. Edit [tokens.json](./tokens.json) and update any affected tables, [palette.svg](./palette.svg) or examples here. Keep new habit keys aligned with the shared model.
2. Run `./gradlew :app:shared:jvmTest` to check the Compose colors, including habit buttons, badges and contribution cells.
3. Review both themes at phone and desktop widths. Check long labels, increased text size, keyboard focus, and empty, partial and completed days. Screenshots in UI pull requests are optional.

## Asset sources

The font files come from [Vercel's Geist repository](https://github.com/vercel/geist-font/tree/d07fbc10040381664adb11ca590ba9402ee1914c/fonts) under the [SIL Open Font License](./fonts/OFL.txt). The mockups use [Lucide](https://lucide.dev/icons/) under the [Lucide and Feather licenses](./LUCIDE-LICENSE.txt). Settings show these texts from copies in `app/shared/src/commonMain/composeResources/files/licenses/`. Update the copies together with the originals.
