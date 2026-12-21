import { useEffect, useState } from 'react'
import { ArrowRight, CalendarDays, ClipboardCheck, Mic } from 'lucide-react'
import api from '../api/client'
import { duration, formatDay } from '../planner/common'
import './insights.css'

const short = iso => formatDay(iso, { day: 'numeric', month: 'short' })
const range = days => days.length === 1 ? short(days[0].date) : short(days[0].date) + ' – ' + short(days.at(-1).date)

function Study({ weeks, go }) {
  const [selected, select] = useState(weeks.length - 1)
  const week = weeks[selected]
  const peak = Math.max(...weeks.map(w => w.minutes))
  const previous = weeks[selected - 1]
  const diff = week.minutes - (previous?.minutes || 0)
  const compare = previous?.days.length === 7 && week.days.length === 7
  return <section className="panel">
    <div className="db-line">
      <h2 className="flex items-center gap-2"><CalendarDays className="accent" size={21}/> Study time</h2>
      <button className="text-link" onClick={() => go('dashboard')}>Log time on dashboard <ArrowRight size={16}/></button>
    </div>
    <p>All career paths · Last 28 days or since you joined · India time</p>
    {peak === 0 ? <p className="notice mt-4">No time logged yet. Add a study session on your dashboard. Checking off a task alone won’t add minutes.</p> :
      <div className="db-duo mt-5 items-start">
        <div role="group" aria-label="Choose a study period" className="grid gap-2">
          {weeks.map(({ days, minutes }, i) =>
            <button key={days[0].date} className="in-week" aria-pressed={selected === i} onClick={() => select(i)}>
              <span className="db-line"><span>{range(days)}</span><b>{duration(minutes)}</b></span>
              <span className="in-rail"><span style={{ width: 100 * minutes / peak + '%' }}/></span>
            </button>)}
        </div>
        <div aria-live="polite" aria-atomic="true" className="in-detail">
          <b>{duration(week.minutes)} logged · {week.activeDays} of {week.days.length} {week.days.length === 1 ? 'day' : 'days'}</b>
          {compare && <p>{diff === 0 ? 'Same logged time as the previous 7 days.' :
            duration(Math.abs(diff)) + (diff > 0 ? ' more' : ' less') + ' than the previous 7 days.'}</p>}
          <ol className="in-days">
            {week.days.map(d => <li key={d.date}>
              <span>{formatDay(d.date, { weekday: 'short' })}</span>
              <strong>{duration(d.minutes)}</strong>
              <span>{short(d.date)}</span>
            </li>)}
          </ol>
          {week.days.length < 7 && <p className="db-note">This first period starts on your signup date.</p>}
        </div>
      </div>}
  </section>
}

function Results({ scores, outOf }) {
  const change = scores.at(-1).points - scores.at(-2)?.points
  return <div className="mt-4" aria-live="polite">
    <p className="db-note">{scores.length===1?'First completed round':'Last '+scores.length+' completed · Most recent on the right'}</p>
    <ol className="in-scores">
      {scores.map(({ date, points }, i) => <li key={i}>
        <b>{points}/{outOf}</b>
        <span className="in-rail"><span style={{ height: 100 * points / outOf + '%' }}/></span>
        <span>{short(date)}</span>
      </li>)}
    </ol>
    <p>{scores.length === 1 ? 'Finish another round to compare your scores.' :
      change === 0 ? 'Your last two scores are the same.' :
      'Your latest score is ' + Math.abs(change) + (Math.abs(change) === 1 ? ' point' : ' points') +
      (change > 0 ? ' higher' : ' lower') + ' than the previous one.'}</p>
  </div>
}

function Practice({ report, go }) {
  const { checks, review, interviews } = report
  const modes = Object.keys(interviews)
  const [mode, setMode] = useState(modes[0])
  return <>
    <div>
      <div className="eyeline accent mb-1">Practice history</div>
      <h2>{report.career}</h2>
      <p>Compare up to five completed attempts per activity. Different questions can change the score.</p>
    </div>
    <div className="db-duo">
      <section className="panel">
        <h2 className="flex items-center gap-2"><ClipboardCheck className="accent" size={21}/> Skill checks</h2>
        {!checks.length ? <p className="mt-3">Answer three questions in Skill gaps to see your first score and topics to revisit.</p> :
          <>
            <Results scores={checks} outOf={3}/>
            {review.length ? <div className="notice mt-4">
              <b>Revisit {review[0].skill} first</b>
              <p>Topics by number of missed questions</p>
              <ul>{review.map(t => <li key={t.skill} className="db-line mt-2">
                <span>{t.skill}</span><b>{t.missed} of {t.attempts} missed</b>
              </li>)}</ul>
            </div> : <p className="mt-3">All answers correct in these checks. Try using one of those skills in a project.</p>}
          </>}
        <button className="text-link mt-2" onClick={() => go('gaps')}>Open skill gaps <ArrowRight size={16}/></button>
      </section>
      <section className="panel">
        <h2 className="flex items-center gap-2"><Mic className="accent" size={21}/> Mock interviews</h2>
        {!mode ? <p className="mt-3">Finish a three-question interview to see your scores grouped by interview type.</p> :
          <>
            <div className="in-modes" role="group" aria-label="Interview type">
              {modes.map(m => <button key={m} aria-pressed={mode===m} onClick={() => setMode(m)}>{m}</button>)}
            </div>
            <Results scores={interviews[mode]} outOf={12}/>
            <p className="mt-3">Each answer can match four rubric keywords or phrases. Check your answer against the examples for technical accuracy.</p>
          </>}
        <button className="text-link mt-2" onClick={() => go('interview')}>Open mock interview <ArrowRight size={16}/></button>
      </section>
    </div>
  </>
}

export default function Insights({ go }) {
  const [report, setReport] = useState(null)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  useEffect(() => {
    const ctrl = new AbortController()
    api.get('/insights', { signal: ctrl.signal })
      .then(({ data }) => { if (!ctrl.signal.aborted) setReport(data) })
      .catch(e => { if (!ctrl.signal.aborted) setError(e.message) })
    return () => ctrl.abort()
  }, [retry])
  if (error) return <div className="panel"><p className="error" role="alert">{error}</p>
    <button className="btn alt mt-4" onClick={() => { setError(''); setRetry(retry+1) }}>Try again</button></div>
  if (!report) return <p role="status">Calculating your study and practice trends…</p>
  return <div className="db-grid">
    <Study weeks={report.weeks} go={go}/>
    <Practice report={report} go={go}/>
  </div>
}
