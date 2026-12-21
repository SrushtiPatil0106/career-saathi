import { useState } from 'react'
import { ArrowRight } from 'lucide-react'

export const levels = ['Missing', 'Beginner', 'Working', 'Independent', 'Advanced']

// Study days have no time of day. Always parse them without a browser time-zone shift.
export function indiaToday() {
  return new Intl.DateTimeFormat('en-CA', {
    year: 'numeric', month: '2-digit', day: '2-digit', timeZone: 'Asia/Kolkata',
  }).format(new Date())
}

export function plusDays(iso, count) {
  const day = new Date(iso + 'T00:00:00Z')
  day.setUTCDate(day.getUTCDate() + count)
  return day.toISOString().slice(0, 10)
}

export function formatDay(iso, style = { day: 'numeric', month: 'short', year: 'numeric' }) {
  return new Date(iso + 'T00:00:00Z').toLocaleDateString('en-IN', { ...style, timeZone: 'UTC' })
}

export function duration(minutes) {
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return [h && h + 'h', m && m + 'm'].filter(Boolean).join(' ') || '0m'
}

export function Meter({ label, value }) {
  return <div className="pl-meter" role="progressbar" aria-label={label} aria-valuenow={value}
    aria-valuemin="0" aria-valuemax="100"><span style={{ width: value + '%' }} /></div>
}

export function NoPath({ go }) {
  return <div className="panel pl-stack">
    <h2>Choose your first career path</h2>
    <p>Compare your recommendations and choose a role to see your skill gaps and schedule.</p>
    <button className="btn" onClick={() => go('careers')}>Explore careers <ArrowRight size={16} /></button>
  </div>
}

// All saves refresh the same snapshot in the parent. No optimistic success states.
export function useSave(update) {
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  async function save(path, data, onSaved) {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      const result = await update('put', path, data)
      onSaved?.(result)
    } catch (e) {
      setError(e.message || 'Could not save your changes. Please try again.')
    } finally {
      setBusy(false)
    }
  }
  return { save, error, busy, setError }
}
