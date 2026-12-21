import { useRef, useState } from 'react'
import {
  ArrowUpRight, CalendarDays, CalendarCheck, Check, ChevronLeft, ChevronRight, Clock3, ListChecks,
  LockKeyhole, Pause, Play, Settings2, Target,
} from 'lucide-react'
import DeadlineCheck from './DeadlineCheck'
import { duration, formatDay, indiaToday, Meter, NoPath, plusDays, useSave } from './common'

function distinctSkills(tasks) {
  return [...new Set(tasks.map(task => task.skill))].filter(Boolean)
}

function startOfWeek(day) {
  const weekday = new Date(day + 'T00:00:00Z').getUTCDay()
  const daysSinceMonday = (weekday + 6) % 7
  return plusDays(day, -daysSinceMonday)
}

// A week that crosses a month boundary belongs to the month of its Monday.
function weeksFor(tasks) {
  const groups = new Map()
  for (const task of tasks) {
    const key = task.date ? startOfWeek(task.date) : 'later'
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(task)
  }
  return [...groups.keys()].sort().map(key => {
    const items = groups.get(key)
    const label = key === 'later' ? 'Unscheduled' :
      formatDay(key, { month: 'short', day: 'numeric' }) + ' – ' + formatDay(plusDays(key, 6))
    return { key, label, items }
  })
}

function Task({ task, isNext, busy, toggle }) {
  const locked = !task.ready && !task.completed
  return <div className={'pl-task' + (isNext ? ' pl-next' : '')}>
    <label className="pl-toggle">
      <input type="checkbox" disabled={busy || locked} checked={task.completed}
        aria-label={task.title} onChange={() => toggle(task)} />
    </label>
    <div className="pl-stack pl-compact grow">
      <div className="pl-between">
        <div className="pl-row">
          <span className="pl-tag">{task.kind}</span>
          {isNext && <strong className="accent">Next up</strong>}
          {task.completed && <span className="pl-row pl-success"><Check size={15} /> Done</span>}
          {locked && <span className="pl-row pl-muted"><LockKeyhole size={14} /> Locked</span>}
        </div>
        <span className="pl-row pl-muted"><Clock3 size={14} />{duration(task.minutes)}</span>
      </div>
      <strong>{task.title}</strong>
      <p>{task.instructions}</p>
      {task.url && /^https:\/\//.test(task.url) &&
        <a className="pl-row accent font-semibold w-fit" href={task.url} target="_blank" rel="noopener noreferrer">
          {task.skill} resource <ArrowUpRight size={15} />
        </a>}
    </div>
  </div>
}

export function Roadmap({ plan, go, update }) {
  const [checking, setChecking] = useState(false)
  const checkButton = useRef(null)
  const [pickedWeek, setPickedWeek] = useState('')
  const [filter, setFilter] = useState('All tasks')
  const [message, setMessage] = useState('')
  const { save, busy, error, setError } = useSave(update)
  const { tasks, selected, progress, profile, nextId, finish, warning } = plan
  if (!selected) return <NoPath go={go} />

  const weeks = weeksFor(tasks)
  const nextTask = tasks.find(task => task.id === nextId) || tasks.find(task => !task.completed)
  const suggestedWeek = nextTask?.date ? startOfWeek(nextTask.date) : 'later'
  const active = weeks.find(w => w.key === pickedWeek) || weeks.find(w => w.key === suggestedWeek) || weeks[0]
  const current = weeks.indexOf(active)
  const visible = (active?.items || []).filter(task => filter === 'All tasks' ||
    (filter === 'Done' ? task.completed : !task.completed))
  const days = [...new Set(visible.map(task => task.date))].sort()
  const month = active?.key.slice(0, 7)
  const monthTasks = weeks.filter(w => w.key.startsWith(month)).flatMap(w => w.items)
  const done = tasks.filter(task => task.completed).length
  const today = indiaToday()
  function select(key) {
    setPickedWeek(key)
    setFilter('All tasks')
    setMessage('')
    setError('')
  }

  function applySchedule(settings) {
    setMessage('')
    save('/plan/schedule', settings, () => {
      select('')
      setChecking(false)
      setMessage('Schedule saved. ' + (profile.paused ? 'Your schedule remains paused.' : 'Your task dates have been updated.'))
      requestAnimationFrame(() => checkButton.current?.focus())
    })
  }

  function changePause() {
    setChecking(false)
    setMessage('')
    save('/profile', { ...profile, paused: !profile.paused }, () => {
      select('')
      setMessage(profile.paused ? 'Schedule resumed.' : 'Schedule paused. Your progress is saved.')
    })
  }

  function toggle(task) {
    setChecking(false)
    setMessage('')
    save('/tasks/' + task.id, { completed: !task.completed }, () => {
      setMessage(task.completed ? 'Task reopened.' : 'Task completed. Your progress is saved.')
    })
  }

  return <div className="pl-root pl-stack">
    <div className="panel pl-stack">
      <div className="pl-between">
        <h2>{selected}</h2>
        <div className="pl-row">
          <button className="btn alt" onClick={changePause} disabled={busy}>
            {profile.paused ? <Play size={16} /> : <Pause size={16} />}
            {profile.paused ? 'Resume' : 'Pause'}
          </button>
          <button className="btn alt" onClick={() => go('profile')}>
            <Settings2 size={16} /> Edit profile
          </button>
        </div>
      </div>
      <div className="pl-stack pl-compact">
        <div className="pl-between">
          <span>{done} of {tasks.length} tasks completed</span><strong className="accent">{progress}%</strong>
        </div>
        <Meter value={progress} label="Roadmap completion" />
      </div>
      <div className="pl-plan-stats">
        <span><Clock3 /> Daily budget <b>{duration(profile.dailyMinutes)}</b></span>
        <span><Target /> Target <b>{formatDay(profile.targetDate)}</b></span>
        <span><CalendarDays /> Estimated finish <b>{finish ? formatDay(finish) : tasks.length && tasks.length === done ? 'Complete' : 'Unscheduled'}</b></span>
        {done < tasks.length && <button ref={checkButton} className="text-link" disabled={busy}
          aria-expanded={checking} aria-controls="deadline-panel"
          onClick={() => { setChecking(!checking); setError(''); setMessage('') }}>
          <CalendarCheck size={16} /> {checking ? 'Close deadline check' : 'Check deadline'}
        </button>}
      </div>
      {warning && <div className="notice">{warning}</div>}
      {profile.paused ? <p>Your schedule is paused. Resume to assign dates to the remaining work.</p>
        : profile.exams.includes(today) ? <p>You have an exam today. Take this day off.</p>
        : tasks.length > 0 && done === tasks.length ? <p className="pl-success">All tasks completed. Review your skill ratings in your profile.</p>
        : <p>Complete tasks in order. Dates show when to start each task, which can take more than one day.
          Adjust exam dates under Study time in your profile.</p>}
      <div id="deadline-panel" hidden={!checking}>
        {checking && <DeadlineCheck profile={profile} today={today} saving={busy} onApply={applySchedule} />}
      </div>
    </div>
    {error && <div className="error" role="alert">{error}</div>}
    {message && <span className="pl-success" role="status">{message}</span>}
    {active ? <>
      <div className="panel pl-stack">
        <div className="pl-between">
          <div>
            <h3>{active.key === 'later' ? 'Unscheduled work' : formatDay(active.key, { month: 'long', year: 'numeric' }) + ' milestone'}</h3>
            <p>{distinctSkills(monthTasks).join(' · ')}</p>
          </div>
          <strong className="pl-row accent"><ListChecks size={18} /> {monthTasks.filter(t => t.completed).length} / {monthTasks.length}</strong>
        </div>
        <div className="pl-between">
          <div className="pl-week">
            <button className="btn alt" disabled={current <= 0} aria-label="Previous week" onClick={() => select(weeks[current - 1].key)}>
              <ChevronLeft size={16} />
            </button>
            <select value={active.key} aria-label="Study week" onChange={e => select(e.target.value)}>
              {weeks.map(week => <option value={week.key} key={week.key}>{week.label}</option>)}
            </select>
            <button className="btn alt" disabled={current === weeks.length - 1} aria-label="Next week" onClick={() => select(weeks[current + 1].key)}>
              <ChevronRight size={16} />
            </button>
          </div>
          {nextTask && active.key !== suggestedWeek && <button className="btn alt" onClick={() => select(suggestedWeek)}>Go to next task</button>}
        </div>
        <div className="pl-between">
          <span className="pl-muted">This week · {distinctSkills(active.items).join(', ')} · {duration(active.items.reduce((n, t) => n + t.minutes, 0))}</span>
          <div className="pl-row">
            {['All tasks', 'To do', 'Done'].map(item => <button className="pl-chip" key={item}
              aria-pressed={filter === item} onClick={() => setFilter(item)}>{item}</button>)}
          </div>
        </div>
      </div>
      {!days.length && <p className="panel">No matching tasks this week. Switch to All tasks or choose another week.</p>}
      {days.map(date => <section key={date || 'later'} className="panel pl-stack">
        <div className="pl-between">
          <h3>{date ? formatDay(date, { weekday: 'long', day: 'numeric', month: 'short' }) : 'Awaiting schedule'}</h3>
          {date === today && <span className="pl-tag">Today</span>}
        </div>
        {visible.filter(task => task.date === date).map(task =>
          <Task key={task.id} task={task} isNext={task.id === nextId} toggle={toggle} busy={busy} />)}
      </section>)}
    </> : <div className="panel pl-stack">
      <p>No tasks to schedule. Check your skill ratings or explore a different role.</p>
      <button className="btn alt" onClick={() => go('careers')}>Explore paths</button>
    </div>}
  </div>
}
