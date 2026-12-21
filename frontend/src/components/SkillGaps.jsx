import { skillGaps } from '../lib/format'
import Card from './Card'

// Which missing skills come up most over all listed jobs: what to learn next.
export default function SkillGaps({ matches }) {
  const gaps = skillGaps(matches)
  if (gaps.length === 0) return null
  return (
    <Card as="section">
      <h2 className="text-lg font-semibold">Skills to learn next</h2>
      <p className="mb-4 mt-0.5 text-sm text-muted">Asked for in your {matches.length} jobs, but not on your DevProfile</p>
      <ul className="space-y-3">
        {gaps.map(([skill, count]) => (
          <li key={skill} className="text-sm">
            <div className="mb-1 flex justify-between gap-3">
              <span className="min-w-0 break-words">{skill}</span>
              <span className="shrink-0 font-mono text-muted">{count} {count === 1 ? 'job' : 'jobs'}</span>
            </div>
            <div className="h-1.5 rounded-full bg-surface-2">
              <div className="h-full rounded-full bg-accent" style={{ width: `${(count / gaps[0][1]) * 100}%` }} />
            </div>
          </li>
        ))}
      </ul>
    </Card>
  )
}
