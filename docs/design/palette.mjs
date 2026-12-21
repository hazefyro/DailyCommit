import { readFileSync } from 'node:fs'

const read = file => readFileSync(new URL(file, import.meta.url), 'utf8')
const { interface: ui, habits, opacity, contributionGrid } = JSON.parse(read('tokens.json'))

function channels(hex) {
    if (!/^#[0-9a-f]{6}$/i.test(hex)) throw new Error('Invalid color ' + hex)
    return hex.slice(1).match(/../g).map(pair => parseInt(pair, 16))
}

function composite(accent, background, alpha) {
    if (!(alpha >= 0 && alpha <= 1)) throw new Error('Invalid opacity ' + alpha)
    const base = channels(background)
    return '#' + channels(accent).map((value, i) =>
        Math.round(alpha * value + (1 - alpha) * base[i]).toString(16).padStart(2, '0')
    ).join('')
}

function luminance(hex) {
    const [r, g, b] = channels(hex).map(value => {
        const c = value / 255
        return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4
    })
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

function checkContrast(ink, background, minimum) {
    const a = luminance(ink)
    const b = luminance(background)
    const ratio = (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05)
    if (ratio < minimum) throw new Error(`${ink} on ${background} gives ${ratio}, below ${minimum}:1`)
    return ratio
}

const height = 94 + Object.keys(habits).length * 42
const svg = [
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 920 ${height}" font-family="Geist, sans-serif">`,
    '  <title>DailyCommit habit colors in True Black and White</title>',
    '  <desc>Each row pairs a HabitColor key with its design name and hexadecimal values.</desc>',
]

for (const [mode, title, x] of [['trueBlack', 'True Black', 0], ['white', 'White', 460]]) {
    const color = key => ui[key][mode]
    const surfaces = ['canvas', 'surface', 'raised'].map(color)
    const text = []
    const graphics = []
    for (const base of [...surfaces, color('empty')]) {
        text.push(checkContrast(color('text'), base, 7))
        text.push(checkContrast(color('muted'), base, 7))
        graphics.push(checkContrast(color('indicator'), base, 3))
    }
    text.push(checkContrast(color('onPrimary'), color('primary'), 7))
    svg.push(
        `  <g transform="translate(${x} 0)" fill="${color('text')}">`,
        `    <rect width="460" height="${height}" fill="${color('canvas')}"/>`,
        `    <text x="24" y="40" font-weight="700" font-size="24">${title}</text>`,
        `    <path d="M24 60H436" stroke="${color('line')}"/>`,
    )
    for (const [index, [key, habit]] of Object.entries(habits).entries()) {
        const hex = habit[mode]
        text.push(checkContrast(color('onPrimary'), hex, 7))
        text.push(checkContrast(hex, color('empty'), 7))
        for (const base of surfaces) {
            text.push(checkContrast(hex, base, 7))
            for (const alpha of [opacity.badgeTint, opacity.partialDayTint]) {
                const tint = composite(hex, base, alpha)
                text.push(checkContrast(hex, tint, 7))
                text.push(checkContrast(color('text'), tint, 7))
            }
            for (const alpha of contributionGrid.progressOpacity) {
                const cell = composite(hex, base, alpha)
                graphics.push(checkContrast(cell, base, 3))
                graphics.push(checkContrast(cell, color('empty'), 3))
            }
        }
        if (!/^[A-Z_]+$/.test(key) || !/^[a-zA-Z ]+$/.test(habit.designName)) {
            throw new Error('Check palette labels for ' + key)
        }
        svg.push(
            `    <g transform="translate(24 ${76 + index * 42})" font-size="16">`,
            `      <rect width="36" height="32" rx="9" fill="${hex}"/>`,
            `      <path d="M11 16l5 5 9-10" fill="none" stroke="${color('onPrimary')}" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"/>`,
            `      <text x="52" y="22" font-family="monospace" font-weight="600">${key}</text>`,
            `      <text x="196" y="22" fill="${color('muted')}">${habit.designName}</text>`,
            `      <text x="412" y="22" text-anchor="end" font-family="monospace">${hex}</text>`,
            '    </g>',
        )
    }
    svg.push('  </g>')
    if (process.argv.includes('--check')) {
        console.log(`${title} minimum contrast   text ${Math.min(...text).toFixed(2)}:1   graphics ${Math.min(...graphics).toFixed(2)}:1`)
    }
}

const preview = [...svg, '</svg>', ''].join('\n')
if (process.argv.includes('--check')) {
    if (read('palette.svg') !== preview) throw new Error('Regenerate palette.svg from tokens.json')
} else {
    process.stdout.write(preview)
}
