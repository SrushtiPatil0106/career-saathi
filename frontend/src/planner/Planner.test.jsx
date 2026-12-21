import { expect, it, vi } from 'vitest'
import { render, screen, waitFor, fireEvent } from '@testing-library/react'
import { Onboarding, Profile } from './ProfileForm'
import { Roadmap } from './Roadmap'
import { indiaToday, plusDays, duration } from './common'

const change = (field, value) => fireEvent.change(field, { target: { value } })

const plan = {
  profile: null,
  skills: ['Java', 'SQL'],
  careers: [{ name: 'Java Backend Developer', interests: ['Web'] }],
}
const profile = {
  fullName: 'Test Student', degree: 'B.Tech', branch: 'CSE', year: 1, skills: { Java: 3 },
  goals: '', interests: ['Web'], preferred: ['Java Backend Developer'], paused: false,
  exams: [plusDays(indiaToday(), 14)], dailyMinutes: 90, targetDate: plusDays(indiaToday(), 90),
}


it('submits a complete onboarding profile once with numeric skill levels and distinct exam dates', async () => {
  const update = vi.fn().mockResolvedValue({ ...plan, profile })
  const go = vi.fn()
  render(<Onboarding plan={plan} update={update} go={go} />)
  change(screen.getByLabelText('Full name'), profile.fullName)
  change(screen.getByLabelText('Degree'), profile.degree)
  change(screen.getByLabelText('Branch or major'), profile.branch)
  const next = () => fireEvent.click(screen.getByRole('button', { name: 'Continue' }))
  next()
  fireEvent.click(screen.getByRole('button', { name: 'Java' }))
  change(screen.getByLabelText('Java proficiency'), '3')
  next()
  fireEvent.click(screen.getByRole('button', { name: 'Web' }))
  fireEvent.click(screen.getByRole('button', { name: profile.preferred[0] }))
  next()
  change(screen.getByLabelText('Daily study time'), '90')
  change(screen.getByLabelText('Exam date'), profile.exams[0])
  fireEvent.click(screen.getByRole('button', { name: 'Add date' }))
  change(screen.getByLabelText('Exam date'), profile.exams[0])
  expect(screen.getByRole('button', { name: 'Add date' })).toBeDisabled()
  expect(update).not.toHaveBeenCalled()
  fireEvent.click(screen.getByRole('button', { name: 'See recommendations' }))
  await waitFor(() => expect(go).toHaveBeenCalledWith('careers'))
  expect(update).toHaveBeenCalledTimes(1)
  expect(update).toHaveBeenCalledWith('put', '/profile', profile)
}, 20000)

it('keeps a student’s edits visible on a rejected profile save', async () => {
  const update = vi.fn().mockRejectedValue(new Error('Check your target date.'))
  render(<Profile plan={{ ...plan, profile }} update={update} />)
  fireEvent.click(screen.getByRole('button', { name: 'Study time' }))
  const box = screen.getByLabelText('Pause my study schedule')
  fireEvent.click(box)
  fireEvent.click(screen.getByRole('button', { name: 'Save changes' }))
  expect(update).toHaveBeenCalledWith('put', '/profile', { ...profile, paused: true })
  expect(await screen.findByRole('alert', {}, {timeout: 8000})).toHaveTextContent('Check your target date.')
  expect(box).toBeChecked()
}, 15000)

it('sends the desired completion state, keeps prerequisites locked and supports week changes', async () => {
  const update = vi.fn().mockResolvedValue({})
  const task = { id: '1', date: '2027-01-01', title: 'Learn Java', skill: 'Java', kind: 'Lesson', minutes: 45, ready: true, completed: false }
  const tasks = [task, { ...task, id: '2', ready: false, title: 'Practise Java' },
    { ...task, id: '3', ready: false, date: '2027-01-08', title: 'Review Java' }]
  render(<Roadmap plan={{ ...plan, profile, selected: 'Java Backend Developer', progress: 0, nextId: '1', tasks }} update={update} />)
  expect(screen.getByLabelText('Practise Java')).toBeDisabled()
  fireEvent.click(screen.getByLabelText('Learn Java'))
  expect(update).toHaveBeenCalledWith('put', '/tasks/1', { completed: true })
  fireEvent.click(screen.getByRole('button', { name: 'Next week' }))
  expect(screen.getByLabelText('Review Java')).toBeDisabled()
  expect(screen.queryByLabelText('Practise Java')).not.toBeInTheDocument()
}, 15000)

it('formats study durations and moves across month and year boundaries', () => {
  expect(duration(0)).toBe('0m')
  expect(duration(90)).toBe('1h 30m')
  expect(plusDays('2028-02-28', 1)).toBe('2028-02-29')
  expect(plusDays('2028-12-31', 1)).toBe('2029-01-01')
})
