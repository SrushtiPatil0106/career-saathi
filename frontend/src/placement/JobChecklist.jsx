import { useState } from 'react'
import { ArrowUpRight } from 'lucide-react'
import api from '../api/client'
import { duration, Meter } from '../planner/common'
import './job.css'

export const samplePosting = `Practice example only · Backend engineering internship
Required skills: Java, SQL and Spring Boot.
Preferred skills: Docker and Git.
Qualifications: B.Tech or B.E. in a related field.
Experience: Freshers welcome.
Responsibilities: Build REST APIs for a campus events app and write tests.`

function studyRange({ completed, firstDay, lastDay }) {
  if (completed) return 'Done'
  return firstDay === lastDay ? 'Day ' + firstDay : 'Days ' + firstDay + '–' + lastDay
}

export default function JobChecklist({plan, disabled, onBusy, onSave}) {
  const [failed, setFailed] = useState(null)
  const { id, tasks, career, createdAt, remainingMinutes, studyDays, dailyMinutes } = plan
  const done = tasks.filter(task => task.completed).length
  async function toggle({position, completed}) {
    if (disabled) return
    onBusy(true)
    setFailed(null)
    try {
      const {data} = await api.put('/placement/job/' + id + '/plan/' + position, {completed: !completed})
      onSave(data)
    } catch (error) { setFailed({position, message: error.message}) }
    finally { onBusy(false) }
  }
  return (
    <section className="job-checklist" aria-label="Preparation plan">
      <div className="job-progress">
        <strong>Preparation plan</strong>
        <span>{done} of {tasks.length} done</span>
      </div>
      <Meter label="Job preparation" value={Math.round(100 * done / tasks.length)} />
      <div role="status" className="job-estimate">
        {remainingMinutes > 0 ? duration(remainingMinutes) + ' left · ' + studyDays +
          (studyDays === 1 ? ' study day' : ' study days') + ' at ' + dailyMinutes + ' min/day' :
          'Plan complete. Practise explaining your work in a mock interview.'}
      </div>
      <small>{career} · {new Date(createdAt).toLocaleString('en-IN')}</small>
      <p>Rule-based estimates cover one exercise per gap. Day 1 is your next study session.
        Check each requirement against the posting. This checklist is separate from your roadmap.</p>
      {tasks.map(task => (
        <div key={task.position} className={'job-step' + (task.completed ? ' done' : '')}>
          <label>
            <input type="checkbox" checked={task.completed} disabled={disabled}
              aria-label={'Complete ' + task.skill + ' exercise'} onChange={() => toggle(task)} />
            <span>
              <strong>{task.skill}</strong>
              <small>{task.priority} · {task.minutes} min · {studyRange(task)}</small>
            </span>
          </label>
          <div className="job-step-body">
            <p>{task.exercise}</p>
            {task.resourceUrl?.startsWith('https://') &&
              <a href={task.resourceUrl} target="_blank" rel="noopener noreferrer" className="text-link">
                {task.skill} resource <ArrowUpRight size={15} />
              </a>}
            {failed?.position === task.position &&
              <div role="alert" className="error mt-2">{failed.message} Reopen the plan to check its saved state.</div>}
          </div>
        </div>
      ))}
      <small className="mt-3">Reopen your saved checklist under Recent comparisons.</small>
    </section>
  )
}
