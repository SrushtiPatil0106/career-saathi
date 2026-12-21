import { afterEach, expect, it, vi } from 'vitest'
import { act, fireEvent, render, screen } from '@testing-library/react'
import { Roadmap } from './Roadmap'
import { formatDay, indiaToday, plusDays } from './common'
import api from '../api/client'

vi.mock('../api/client', () => ({ default: { post: vi.fn() } }))
afterEach(() => vi.resetAllMocks())

const today = indiaToday()
const targetDate = plusDays(today, 2)
const finish = plusDays(today, 3)
const plan = {
  selected: 'Java Backend Developer',
  tasks: [{ id: '1', skill: 'SQL', title: 'Practise joins', kind: 'Practice', minutes: 45, date: today, ready: true }],
  profile: { dailyMinutes: 30, exams: [plusDays(today, 1)], targetDate, paused: false },
  progress: 0, nextId: '1', finish,
}
const forecast = {
  dailyMinutes: 30, targetDate, remainingMinutes: 75, studyDays: 2, examDays: 1, loggedToday: 15,
  capacityMinutes: 45, shortfallMinutes: 30, minimumDailyMinutes: 45, finish, onTrack: false, paused: false,
}
const button = name => screen.getByRole('button', { name })
const click = name => fireEvent.click(button(name))
const change = (label, value) => fireEvent.change(screen.getByLabelText(label), { target: { value } })
function open(snapshot = plan, update = vi.fn().mockResolvedValue({})) {
  render(<Roadmap plan={snapshot} update={update} />)
  click('Check deadline')
  return update
}

it('checks a proposed pace on the server and requires an explicit save', async () => {
  api.post.mockResolvedValueOnce({ data: forecast }).mockResolvedValueOnce({ data: {
    ...forecast, dailyMinutes: 45, finish: targetDate, capacityMinutes: 75, shortfallMinutes: 0, onTrack: true,
  } })
  const update = open()
  expect(api.post).not.toHaveBeenCalled()
  click('Preview schedule')
  expect(await screen.findByRole('status')).toHaveTextContent('30m short')
  expect(screen.getByRole('status')).toHaveTextContent('2 study days')
  expect(screen.getByRole('status')).toHaveTextContent('1 exam day excluded')
  expect(screen.getByRole('status')).toHaveTextContent('15m logged today')
  expect(api.post).toHaveBeenCalledWith('/plan/preview', { dailyMinutes: 30, targetDate }, expect.anything())
  expect(screen.queryByText('Apply schedule')).not.toBeInTheDocument()
  click('Try 45 min/day')
  expect(await screen.findByRole('status')).toHaveTextContent('Fits your target')
  expect(api.post).toHaveBeenLastCalledWith('/plan/preview', { dailyMinutes: 45, targetDate }, expect.anything())
  expect(update).not.toHaveBeenCalled()
  click('Apply schedule')
  expect(await screen.findByText(/Schedule saved/)).toBeInTheDocument()
  expect(update).toHaveBeenCalledWith('put', '/plan/schedule', { dailyMinutes: 45, targetDate })
  expect(button('Check deadline')).toHaveAttribute('aria-expanded', 'false')
})

it('suggests a later date for an exam-only period and leaves a paused plan untouched', async () => {
  const snapshot = { ...plan, profile: { ...plan.profile, paused: true, exams: [today] }, finish: null }
  api.post.mockResolvedValueOnce({ data: { ...forecast, paused: true, minimumDailyMinutes: null,
    targetDate: today, studyDays: 0, capacityMinutes: 0, shortfallMinutes: 75 } })
    .mockResolvedValueOnce({ data: { ...forecast, targetDate: finish, paused: true, onTrack: true } })
  const update = open(snapshot)
  expect(screen.getByText(/assumes you resume today/)).toBeVisible()
  change('Target date', today)
  click('Preview schedule')
  expect(await screen.findByRole('status')).toHaveTextContent('All days through this target are exam days')
  expect(screen.queryByText(/min\/day/)).not.toBeInTheDocument()
  click('Try ' + formatDay(finish))
  await screen.findByText('Fits your target')
  expect(screen.getByLabelText('Target date')).toHaveValue(finish)
  click('Close deadline check')
  expect(update).not.toHaveBeenCalled()
})

it('ignores cancelled forecasts and invalidates results as soon as fields change', async () => {
  let resolveOld
  api.post.mockImplementationOnce(() => new Promise(resolve => { resolveOld = resolve }))
    .mockResolvedValueOnce({ data: { ...forecast, dailyMinutes: 60, onTrack: true } })
  open()
  click('Preview schedule')
  change('Minutes per day', '60')
  expect(api.post.mock.calls[0][2].signal.aborted).toBe(true)
  click('Preview schedule')
  await screen.findByText('Fits your target')
  await act(async () => resolveOld({ data: forecast }))
  expect(screen.getByRole('status')).toHaveTextContent('Fits your target')
  expect(button('Apply schedule')).toBeEnabled()
  change('Target date', finish)
  expect(screen.queryByText('Apply schedule')).not.toBeInTheDocument()
  expect(screen.queryByRole('status')).not.toBeInTheDocument()
})

it('retains draft values after a failed preview and a failed save', async () => {
  api.post.mockRejectedValueOnce(new Error('Network unavailable'))
    .mockResolvedValueOnce({ data: { ...forecast, dailyMinutes: 35 } })
  open(plan, vi.fn().mockRejectedValue(new Error('Could not update plan')))
  change('Minutes per day', '35')
  click('Preview schedule')
  expect(await screen.findByRole('alert')).toHaveTextContent('Network unavailable')
  click('Preview schedule')
  await screen.findByText('Apply schedule')
  click('Apply schedule')
  expect(await screen.findByRole('alert')).toHaveTextContent('Could not update plan')
  expect(screen.getByLabelText('Minutes per day')).toHaveValue(35)
  expect(button('Apply schedule')).toBeEnabled()
})

it('hides the check when there are no remaining tasks', () => {
  render(<Roadmap plan={{ ...plan, tasks: [], nextId: null, finish: null }} update={vi.fn()} />)
  expect(screen.queryByText('Check deadline')).not.toBeInTheDocument()
})
