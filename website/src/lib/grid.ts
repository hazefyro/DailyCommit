import tokens from "../../../docs/design/tokens.json";
import { type Day, type History, toDate, weekday } from "./history";

const { cellSize: CELL, gap: GAP, radius: RADIUS } = tokens.contributionGrid.wide;
const PITCH = CELL + GAP;
const MONTHS_HEIGHT = 16;

export const MONTHS = "January February March April May June July August September October November December".split(" ");

export function gridViewBox(weeks: number, hasMonths: boolean): string {
    const top = hasMonths ? MONTHS_HEIGHT : 0;
    return `0 ${-top} ${weeks * PITCH - GAP} ${7 * PITCH - GAP + top}`;
}

/** Draws the squares of the grid. It runs during the build and again in the browser, where today is known. */
export function gridSquares(history: History, today: Day, weeks: number, hasMonths: boolean): string {
    const first = today - weekday(today) - (weeks - 1) * 7;
    let squares = "";
    for (let day = first; day <= today; day++) {
        const x = Math.floor((day - first) / 7) * PITCH;
        const y = weekday(day) * PITCH;
        const progress = history.get(day) ?? 0;
        const isToday = day === today;
        // The ring of today leaves space for a smaller square inside
        const inset = isToday ? 2.75 : 0;
        const size = CELL - 2 * inset;
        if (isToday) {
            squares += `<rect class="ring" data-day="${day}" x="${x + 0.75}" y="${y + 0.75}" width="${CELL - 1.5}" height="${CELL - 1.5}" rx="${RADIUS}"/>`;
        }
        if (!isToday || progress) {
            const level = progress ? Math.ceil(progress * 4) : 0;
            squares += `<rect class="square l${level}" data-day="${day}" x="${x + inset}" y="${y + inset}" width="${size}" height="${size}" rx="${isToday ? 1.75 : RADIUS}"/>`;
        }
        const date = toDate(day);
        if (hasMonths && weekday(day) === 0 && date.getUTCDate() <= 7 && today - day > 7) {
            squares += `<text x="${x}" y="-6">${MONTHS[date.getUTCMonth()]!.slice(0, 3)}</text>`;
        }
    }
    return squares;
}
