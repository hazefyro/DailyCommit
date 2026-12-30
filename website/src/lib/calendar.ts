import { MONTHS } from "./grid";
import { type Day, type History, toDate, toDay, weekday } from "./history";

export function monthTitle(month: Date): string {
    return `${MONTHS[month.getUTCMonth()]} ${month.getUTCFullYear()}`;
}

/** The first day of the month that is [offset] months away from today. */
export function monthStart(today: Day, offset: number): Date {
    const date = toDate(today);
    return new Date(Date.UTC(date.getUTCFullYear(), date.getUTCMonth() + offset, 1));
}

/** Draws one month. Past days are buttons and coming days are plain numbers. */
export function calendarDays(history: History, today: Day, month: Date): string {
    const year = month.getUTCFullYear();
    const index = month.getUTCMonth();
    const first = toDay(year, index, 1);
    const count = toDay(year, index + 1, 1) - first;
    let days = "";
    for (let date = 1; date <= count; date++) {
        const day = first + date - 1;
        const column = date === 1 ? ` style="grid-column:${weekday(day) + 1}"` : "";
        if (day > today) {
            days += `<span${column}>${date}</span>`;
            continue;
        }
        const isDone = history.get(day) === 1;
        const label = `${day === today ? "Today, " : ""}${MONTHS[index]} ${date}`;
        const current = day === today ? ` aria-current="date"` : "";
        days += `<button type="button" data-day="${day}" aria-pressed="${isDone}" aria-label="${label}"${current}${column}>${date}</button>`;
    }
    return days;
}
