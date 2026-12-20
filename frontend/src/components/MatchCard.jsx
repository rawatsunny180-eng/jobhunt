import { experience, posted, salary } from '../lib/format'
import Button from './Button'
import Card from './Card'

const color = (score) => (score >= 70 ? 'var(--good)' : score >= 45 ? 'var(--fair)' : 'var(--low)')

function ScoreRing({ score }) {
  const length = 2 * Math.PI * 24
  return (
    <div className="relative h-16 w-16 shrink-0" role="img" aria-label={`Match score ${score} out of 100`}>
      <svg viewBox="0 0 56 56" className="h-full w-full -rotate-90">
        <circle cx="28" cy="28" r="24" fill="none" stroke="var(--border)" strokeWidth="5" />
        <circle cx="28" cy="28" r="24" fill="none" stroke={color(score)} strokeWidth="5" strokeLinecap="round"
          strokeDasharray={length} strokeDashoffset={length * (1 - score / 100)} />
      </svg>
      <span className="absolute inset-0 grid place-items-center font-mono text-lg font-bold">{score}</span>
    </div>
  )
}

function Skills({ label, skills, className }) {
  if (!skills?.length) return null
  return (
    <div>
      <p className="mb-1.5 text-xs text-muted">{label}</p>
      <ul className="flex flex-wrap gap-1.5">
        {skills.map((s) => <li key={s} className={`rounded-full border px-2.5 py-0.5 text-xs ${className}`}>{s}</li>)}
      </ul>
    </div>
  )
}

export default function MatchCard({ match: m, isNew, onHide }) {
  const pay = salary(m.salaryMin, m.salaryMax)
  const facts = [experience(m.minYears), pay && (m.salaryEstimated ? `${pay} (Adzuna estimate)` : pay), posted(m.postedAt)].filter(Boolean)
  const safeUrl = /^https?:\/\//.test(m.url ?? '') ? m.url : null // never open odd links such as javascript:

  return (
    <Card as="article" className="animate-enter transition hover:border-accent/40">
      <div className="flex items-start gap-4">
        <ScoreRing score={m.score} />
        <div className="min-w-0 flex-1">
          <h3 className="text-base font-semibold leading-snug">
            {m.title}
            {isNew && <span className="ml-2 inline-block rounded-full bg-accent/20 px-2 py-0.5 align-middle text-xs font-medium text-[#C4B5FD]">New</span>}
          </h3>
          <p className="mt-0.5 text-sm text-muted">{[m.company, m.location].filter(Boolean).join(', ')}</p>
          <p className="mt-1.5 flex flex-wrap gap-x-4 gap-y-1 text-sm">{facts.map((f) => <span key={f}>{f}</span>)}</p>
        </div>
      </div>
      <p className="mt-4 text-sm leading-relaxed">{m.reason}</p>
      <div className="mt-4 grid gap-4 sm:grid-cols-2">
        <Skills label="You have" skills={m.matchedSkills} className="border-good/40 bg-good/10" />
        <Skills label="You're missing" skills={m.missingSkills} className="border-fair/40 bg-fair/10" />
      </div>
      <details className="mt-4 text-sm">
        <summary className="cursor-pointer text-muted hover:text-text">How this score adds up</summary>
        <p className="mt-2 text-muted">
          Skills {m.skillScore} of 60, experience {m.experienceScore} of 25, location {m.locationScore} of 15.
          {m.partialDescription && ' Adzuna shares only the start of the description, so check the full posting for more requirements.'}
        </p>
      </details>
      <div className="mt-4 flex flex-wrap items-center gap-2">
        {safeUrl && <Button variant="secondary" href={safeUrl}>View job</Button>}
        <Button variant="ghost" onClick={() => onHide(m)}>Not interested</Button>
        <span className="ml-auto text-xs text-muted">
          {m.source === 'Adzuna'
            ? <a href="https://www.adzuna.in" target="_blank" rel="noopener noreferrer" className="inline-block min-w-[116px] py-1 text-right hover:text-text">Jobs by Adzuna</a>
            : `From ${m.company}'s careers page`}
        </span>
      </div>
    </Card>
  )
}
