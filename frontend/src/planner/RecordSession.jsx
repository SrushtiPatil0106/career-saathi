import { useState } from 'react'
import { ChevronDown } from 'lucide-react'
import { duration } from './common'

export default function RecordSession({ task, busy, record }) {
  const [input, setInput] = useState(String(task.sessionMinutes))
  const minutes = Number(input)
  const finish = minutes === task.remainingMinutes

  return <details className="pl-details">
    <summary>Log this session <ChevronDown size={15} /></summary>
    <p>Record up to {duration(task.sessionMinutes)} of practice. This also updates Study activity.
      {task.remainingMinutes === task.sessionMinutes && ' Recording the last minutes completes this task.'}</p>
    <form className="flex flex-wrap items-end gap-3 mt-3"
      onSubmit={event => { event.preventDefault(); record(task, minutes) }}>
      <label className="field">Minutes practised
        <input type="number" required min="1" max={task.sessionMinutes} step="1"
          value={input} onChange={event => setInput(event.target.value)} disabled={busy}/>
      </label>
      <button className="btn" disabled={busy}>{finish ? 'Log & finish task' : 'Log progress'}</button>
    </form>
  </details>
}
