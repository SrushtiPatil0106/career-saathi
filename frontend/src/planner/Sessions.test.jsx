import { it, expect, vi } from 'vitest'
import { fireEvent, render, screen } from '@testing-library/react'
import { Roadmap } from './Roadmap'
import { pendingTime, studySessions } from './sessions'

const date = '2028-02-29'
const split = {
  title: 'Practise SQL', skill: 'SQL', kind: 'Practice', id: 'one', date, ready: true,
  minutes: 30, remainingMinutes: 25,
  sessions: [{ date, minutes: 10 }, { date: '2028-03-01', minutes: 15 }],
}
const plan = {
  selected: 'Java Backend Developer', nextId: 'one', progress: 0,
  profile: { dailyMinutes: 15, targetDate: '2028-03-31', exams: [] },
  tasks: [split],
}

it('splits a week across calendar months with one checkbox for a multi-day goal', () => {
  render(<Roadmap plan={plan} />)
  expect(screen.getByText('February 2028 milestone')).toBeVisible()
  expect(screen.getByText('March 2028 milestone')).toBeVisible()
  expect(screen.getByText('SQL · 10m left')).toBeVisible()
  expect(screen.getByText('SQL · 15m left')).toBeVisible()
  expect(screen.getByText('Week goal · SQL · 25m left')).toBeVisible()
  expect(screen.getByText('Session 2 of 2')).toBeVisible()
  expect(screen.getAllByRole('checkbox')).toHaveLength(1)
})

it('submits only the minutes entered with the displayed date and expected balance', async () => {
  const update = vi.fn().mockResolvedValue({})
  render(<Roadmap plan={plan} update={update} />)
  fireEvent.click(screen.getByText('Log this session', { selector: 'summary' }))
  const input = screen.getByLabelText('Minutes practised')
  expect(input).toHaveValue(10)
  expect(input).toHaveAttribute('max', '10')
  fireEvent.change(input, { target: { value: '7' } })
  fireEvent.click(screen.getByRole('button', { name: 'Log progress' }))
  expect(update).toHaveBeenCalledWith('post', '/tasks/one/practice', { date, minutes: 7, expectedRemaining: 25 })
  expect(await screen.findByRole('status')).toHaveTextContent('7m logged. 18m left')
})

it('labels completion before saving and reports stale submissions', async () => {
  const update = vi.fn().mockRejectedValue(new Error('This session changed.'))
  render(<Roadmap plan={{ ...plan, tasks: [{ ...split, sessions: [{ date, minutes: 10 }], remainingMinutes: 10 }] }} update={update} />)
  fireEvent.click(screen.getByText('Log this session', { selector: 'summary' }))
  fireEvent.click(screen.getByRole('button', { name: 'Log & finish task' }))
  expect(await screen.findByRole('alert')).toHaveTextContent('This session changed.')
  expect(screen.getByLabelText('Practise SQL')).not.toBeChecked()
})

it('keeps paused work unscheduled and excludes completed work from planned time', () => {
  const paused = { ...split, date: null, ready: false, sessions: [] }
  const done = { ...split, ready: false, remainingMinutes: 0, completed: true, sessions: [] }
  const rows = studySessions([paused, done])
  expect(rows[0].date).toBeNull()
  expect(pendingTime(rows)).toBe(25)
  expect(studySessions([split]).map(row => row.ready)).toEqual([true, false])
})
