/** A day as the number of days since January 1, 1970, so that it does not depend on a time zone. */
export type Day = number;

/** How much of the goal was reached on each day, from 0 to 1. Days without an entry are missing. */
export type History = Map<Day, number>;

const DAY_MILLIS = 86_400_000;

export function toDay(year: number, month: number, date: number): Day {
    return Date.UTC(year, month, date) / DAY_MILLIS;
}

/** Today on the clock of the visitor. */
export function currentDay(): Day {
    const now = new Date();
    return toDay(now.getFullYear(), now.getMonth(), now.getDate());
}

/** Read the result with the UTC methods of Date. */
export function toDate(day: Day): Date {
    return new Date(day * DAY_MILLIS);
}

/** 0 is Monday. */
export function weekday(day: Day): number {
    return (day + 3) % 7;
}

export interface SampleOptions {
    seed: number;
    /** Completed days in a row up to yesterday. */
    streak: number;
    best: number;
    /** Whether some days reach only a part of the goal. */
    partial?: boolean;
    today?: number;
}

/** An invented history that gets fuller over time and is the same for every visitor. */
export function sampleHistory(today: Day, options: SampleOptions): History {
    const history: History = new Map();
    let state = options.seed;
    const random = () => {
        state = (state * 16_807) % 2_147_483_647;
        return state / 2_147_483_647;
    };
    const bestStart = options.streak + 9;
    let run = 0;
    for (let ago = 1; ago <= 560; ago++) {
        const roll = random();
        const amount = random();
        const isGap = ago === options.streak + 1 || ago === bestStart - 1 || ago === bestStart + options.best;
        const isStreak = ago <= options.streak || (ago >= bestStart && ago < bestStart + options.best);
        const density = Math.max(0.3, 0.8 - ago / 600);
        let progress = isStreak ? 1 : roll < density && !isGap ? 1 : 0;
        if (progress && !isStreak && options.partial && amount < 0.45) progress = 0.25 + amount;
        // Nothing invented may beat the best streak
        run = progress === 1 ? run + 1 : 0;
        if (run >= options.best && !isStreak) {
            progress = 0;
            run = 0;
        }
        if (progress) history.set(today - ago, progress);
    }
    if (options.today) history.set(today, options.today);
    return history;
}

/** Completed days in a row. Today counts once it is done and never breaks the streak. */
export function currentStreak(history: History, today: Day): number {
    let day = history.get(today) === 1 ? today : today - 1;
    let length = 0;
    while (history.get(day) === 1) {
        length++;
        day--;
    }
    return length;
}

export function bestStreak(history: History): number {
    let best = 0;
    for (const [day, progress] of history) {
        if (progress !== 1 || history.get(day - 1) === 1) continue;
        let length = 1;
        while (history.get(day + length) === 1) length++;
        best = Math.max(best, length);
    }
    return best;
}
