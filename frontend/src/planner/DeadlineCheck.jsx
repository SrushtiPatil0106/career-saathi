import { useEffect, useRef, useState } from 'react'
import { CircleCheck, Clock3 } from 'lucide-react'
import api from '../api/client'
import { duration, formatDay } from './common'
import './deadline.css'

function Forecast({ result, trySettings, saving }) {
  const { remainingMinutes, capacityMinutes, studyDays, examDays, loggedToday,
    minimumDailyMinutes, shortfallMinutes, finish, onTrack, dailyMinutes, targetDate } = result
  if (!remainingMinutes) return <p role="status">All planned work is complete. There’s nothing left to schedule.</p>

  return <div className="pl-forecast">
    <div role="status">
      <div className={'pl-row ' + (onTrack ? 'pl-success' : 'accent')}>
        {onTrack ? <CircleCheck size={18} /> : <Clock3 size={18} />}
        <strong>{onTrack ? 'Fits your target' : duration(shortfallMinutes) + ' short of your target'}</strong>
      </div>
      <dl>
        <div><dt>Work remaining</dt><dd>{duration(remainingMinutes)}</dd></div>
        <div><dt>Time available</dt><dd>{duration(capacityMinutes)}</dd></div>
        <div><dt>Estimated finish</dt><dd>{finish ? formatDay(finish) : 'Unscheduled'}</dd></div>
      </dl>
      <p className="pl-muted">
        {studyDays} study {studyDays === 1 ? 'day' : 'days'} through {formatDay(targetDate)}
        {' · '}{examDays} exam {examDays === 1 ? 'day' : 'days'} excluded
        {' · '}{duration(loggedToday)} logged today
      </p>
      {minimumDailyMinutes != null
        ? <p>The lowest daily setting that fits is <b>{minimumDailyMinutes} min/day</b>.</p>
        : <p>{studyDays === 0 ? 'All days through this target are exam days.' :
          'Even 12 hours per day would leave unfinished work.'} Try a later date.</p>}
    </div>
    <div className="pl-row">
      {minimumDailyMinutes != null && dailyMinutes !== minimumDailyMinutes &&
        <button type="button" className="btn alt" disabled={saving}
          onClick={() => trySettings({ dailyMinutes: minimumDailyMinutes, targetDate })}>
          Try {minimumDailyMinutes} min/day
        </button>}
      {!onTrack && finish &&
        <button type="button" className="btn alt" disabled={saving}
          onClick={() => trySettings({ dailyMinutes, targetDate: finish })}>
          Try {formatDay(finish)}
        </button>}
    </div>
  </div>
}

export default function DeadlineCheck({ profile, today, saving, onApply }) {
  const [minutes, setMinutes] = useState(String(profile.dailyMinutes))
  const [target, setTarget] = useState(profile.targetDate < today ? today : profile.targetDate)
  const [result, setResult] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const request = useRef(null)
  useEffect(() => () => request.current?.abort(), [])

  // Editing invalidates both the displayed forecast and any response still in flight.
  function clearPreview() {
    request.current?.abort()
    setLoading(false)
    setResult(null)
    setError('')
  }

  async function preview(settings) {
    clearPreview()
    setMinutes(String(settings.dailyMinutes))
    setTarget(settings.targetDate)
    const controller = new AbortController()
    request.current = controller
    setLoading(true)
    try {
      const { data } = await api.post('/plan/preview', settings, { signal: controller.signal })
      if (!controller.signal.aborted) setResult(data)
    } catch (e) {
      if (!controller.signal.aborted) setError(e.message || 'Preview unavailable. Please try again.')
    } finally {
      if (!controller.signal.aborted) setLoading(false)
    }
  }

  const changed = profile.dailyMinutes !== Number(minutes) || profile.targetDate !== target
  return <section aria-label="Deadline check" className="pl-deadline">
    <div>
      <h3>Try a different schedule</h3>
      <p>Try 15–720 minutes per day around your saved exams. Your roadmap stays the same until you apply changes.</p>
      {profile.paused && <p><b>Your plan is paused.</b> This estimate assumes you resume today. Applying changes keeps the pause in place.</p>}
      {profile.targetDate < today && <p>The saved target has passed. Choose today or a later date.</p>}
    </div>
    <form onSubmit={e => {
      e.preventDefault()
      if (!loading && !saving) preview({ dailyMinutes: Number(minutes), targetDate: target })
    }}>
      <label className="field">Minutes per day
        <input type="number" min="15" max="720" step="1" required disabled={saving} value={minutes}
          onChange={e => { clearPreview(); setMinutes(e.target.value) }} />
      </label>
      <label className="field">Target date
        <input type="date" min={today} max="9999-12-31" required disabled={saving} value={target}
          onChange={e => { clearPreview(); setTarget(e.target.value) }} />
      </label>
      <button disabled={loading || saving} className={'btn' + (result ? ' alt' : '')}>
        {loading ? 'Checking…' : 'Preview schedule'}
      </button>
    </form>
    {error && <div className="error" role="alert">{error}</div>}
    {result && <>
      <Forecast result={result} trySettings={preview} saving={saving} />
      {changed && result.remainingMinutes > 0 &&
        <button type="button" className="btn pl-apply" disabled={saving} onClick={() =>
          onApply({ dailyMinutes: result.dailyMinutes, targetDate: result.targetDate })}>
          {saving ? 'Saving…' : 'Apply schedule'}
        </button>}
    </>}
  </section>
}
