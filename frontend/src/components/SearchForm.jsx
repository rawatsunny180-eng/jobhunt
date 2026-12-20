import { useState } from 'react'
import Button from './Button'
import Card from './Card'

const field = 'h-10 w-full rounded-control border border-border bg-surface-2 px-3 text-sm outline-none transition placeholder:text-muted focus:border-accent focus:ring-2 focus:ring-accent/30'

export default function SearchForm({ running, disabled, defaults, onSearch }) {
  const [role, setRole] = useState(defaults.role)
  const [location, setLocation] = useState(defaults.location)
  const [maxYears, setMaxYears] = useState(defaults.maxYears)

  const submit = (e) => {
    e.preventDefault()
    onSearch({ role, location, maxYears: Number(maxYears) })
  }

  return (
    <Card as="form" onSubmit={submit} className="grid gap-4 sm:grid-cols-2 lg:grid-cols-[2fr_1.4fr_1.2fr_auto] lg:items-end">
      <label className="text-sm font-medium">
        Role
        <input className={`${field} mt-1.5`} value={role} onChange={(e) => setRole(e.target.value)} required maxLength={100} placeholder="Java developer" />
      </label>
      <label className="text-sm font-medium">
        City
        <input className={`${field} mt-1.5`} value={location} onChange={(e) => setLocation(e.target.value)} required maxLength={100} placeholder="Bengaluru" />
      </label>
      <label className="text-sm font-medium">
        Experience asked
        <select className={`${field} mt-1.5`} value={maxYears} onChange={(e) => setMaxYears(e.target.value)}>
          <option value="0">Fresher only</option>
          <option value="1">Up to 1 year</option>
          <option value="2">Up to 2 years</option>
          <option value="3">Up to 3 years</option>
        </select>
      </label>
      <Button type="submit" disabled={running || disabled} className="lg:min-w-32">{running ? 'Searching…' : 'Find jobs'}</Button>
    </Card>
  )
}
