// 800000 -> "₹8 LPA" ; min and max -> "₹6–9 LPA". Returns null when the posting has no salary.
export function salary(min, max) {
  const lpa = (n) => (n / 100000).toLocaleString('en-IN', { maximumFractionDigits: 1 })
  const a = min || max
  const b = max || min
  if (!a) return null
  return lpa(a) === lpa(b) ? `₹${lpa(a)} LPA` : `₹${lpa(a)}–${lpa(b)} LPA`
}

export function posted(iso) {
  if (!iso) return null
  const days = Math.floor((Date.now() - new Date(iso)) / 86400000)
  if (days < 1) return 'Posted today'
  return days < 31 ? `Posted ${days} day${days === 1 ? '' : 's'} ago` : 'Posted over a month ago'
}

// When the posting gives no years, show the level Gemini judged from the wording instead.
const LEVEL_TEXT = {
  FRESHER: 'Fresher role',
  JUNIOR: 'Junior role, no years given',
  MID: 'Mid-level role, no years given',
  SENIOR: 'Senior role, no years given',
}

export function experience(years, level) {
  if (years === null || years === undefined) return LEVEL_TEXT[level] ?? 'Experience not stated'
  return years === 0 ? 'Freshers can apply' : `Asks for ${years}+ year${years === 1 ? '' : 's'}`
}

// Counts missing skills over all jobs, ignoring upper/lower case: [["Docker", 4], ["AWS", 3], ...]
export function skillGaps(matches) {
  const counts = new Map()
  for (const m of matches) {
    for (const s of m.missingSkills ?? []) {
      const key = s.toLowerCase()
      counts.set(key, [counts.get(key)?.[0] ?? s, (counts.get(key)?.[1] ?? 0) + 1])
    }
  }
  return [...counts.values()].sort((a, b) => b[1] - a[1]).slice(0, 8)
}
