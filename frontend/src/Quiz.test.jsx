import { render, fireEvent, screen, waitFor } from '@testing-library/react'
import { expect, it, vi, beforeEach } from 'vitest'
import Quiz from './Quiz'
import api from './api/client'

vi.mock('./api/client', () => ({ default: { get: vi.fn(), post: vi.fn(), put: vi.fn() } }))
beforeEach(() => vi.resetAllMocks())

const career = 'Java Backend Developer'
const plan = { selected: career }
const skills = ['Java', 'SQL', 'Spring Boot', 'JUnit'].map(skill => ({
  skill, answered: 0, correct: 0, latestCorrect: null, resourceUrl: 'https://dev.java/learn/',
}))
const initial = { career, unfinished: false, skills }
const missed = { ...initial, skills: [{ ...skills[0], answered: 1, latestCorrect: false }, ...skills.slice(1)] }
const questions = skills.slice(0, 3).map(({skill}) => ({ skill, prompt: 'Question on ' + skill, options: ['A', 'B', 'C'] }))
const round = { id: 'round', career, questions }
const quizResult = {
  id: 'round', career, correct: 3, submittedAt: '2026-12-03T12:00:00Z',
  reviews: questions.map(({skill, prompt}) => ({ skill, prompt, response: 'A', expected: 'A', correct: true,
    explanation: 'Detailed explanation', resourceUrl: 'https://dev.java/learn/' })),
}
function prepare(evidence) {
  api.get.mockResolvedValueOnce({data: []}).mockResolvedValueOnce({data: evidence})
}
function mark() {
  screen.getAllByRole('radio', { name: 'A' }).forEach(input => fireEvent.click(input))
  fireEvent.click(screen.getByRole('button', {name: 'Check answers'}))
}

it('keeps untried skills separate and resumes an unfinished check after closing', async () => {
  prepare(initial)
  api.post.mockResolvedValue({data: round})
  render(<Quiz plan={plan} />)
  expect(await screen.findByText('0 of 4 skills practised')).toBeInTheDocument()
  expect(api.get).toHaveBeenCalledWith('/skill-checks/evidence', {params: {career}})
  expect(screen.queryByText('Practise missed skills')).not.toBeInTheDocument()
  fireEvent.click(screen.getByText('Results by skill'))
  expect(screen.getAllByText('No answers yet')).toHaveLength(4)
  fireEvent.click(screen.getByText('Start skill check'))
  await waitFor(() => expect(screen.getByText('Answer all three questions')).toHaveFocus())
  expect(screen.getByText('Check answers')).toBeDisabled()
  fireEvent.click(screen.getByText('Close'))
  fireEvent.click(screen.getByText('Resume skill check'))
  expect(await screen.findByText('Answer all three questions')).toBeInTheDocument()
  expect(api.post).toHaveBeenCalledWith('/skill-checks', { career, retryMissed: false })
}, 15000)

it('requests a focused round and reloads server counts when a missed skill is corrected', async () => {
  prepare(missed)
  api.post.mockResolvedValueOnce({ data: round })
  api.put.mockResolvedValueOnce({ data: quizResult })
  api.get.mockResolvedValueOnce({data: {...initial, skills: skills.map((s,i) => i < 3
    ? {...s, answered: i === 0 ? 2 : 1, correct: 1, latestCorrect: true} : s)}})
  render(<Quiz plan={plan} />)
  fireEvent.click(await screen.findByText('Results by skill'))
  expect(screen.getByText('Last answer missed')).toBeInTheDocument()
  expect(screen.getByText('0 of 1 correct')).toBeInTheDocument()
  fireEvent.click(screen.getByText('Practise missed skills'))
  expect(await screen.findByText('Answer all three questions')).toBeInTheDocument()
  expect(api.post).toHaveBeenCalledWith('/skill-checks', {career, retryMissed:true})
  mark()
  expect(await screen.findByText('3 of 4 skills practised')).toBeInTheDocument()
  expect(api.put).toHaveBeenCalledWith('/skill-checks/round/answers',{answers:[0,0,0]})
  expect(screen.queryByText('Practise missed skills')).not.toBeInTheDocument()
  fireEvent.click(screen.getByText('Results by skill'))
  expect(screen.getAllByText('Last answer correct')).toHaveLength(3)
  expect(screen.getByText('1 of 2 correct')).toBeInTheDocument()
}, 15000)

it('keeps the saved review if refreshing the evidence fails and retries without submitting again', async () => {
  prepare({ ...missed, unfinished: true })
  api.post.mockResolvedValueOnce({ data: round })
  api.put.mockResolvedValueOnce({ data: quizResult })
  api.get.mockRejectedValueOnce(new Error('Report unavailable'))
  prepare(missed)
  render(<Quiz plan={plan} />)
  fireEvent.click(await screen.findByText('Resume skill check'))
  expect(await screen.findByText('Answer all three questions')).toBeInTheDocument()
  mark()
  expect(await screen.findByRole('alert')).toHaveTextContent('Report unavailable')
  expect(screen.getByText(/3 of 3 correct/)).toBeInTheDocument()
  fireEvent.click(screen.getByText('Reload results'))
  expect(await screen.findByText('Practise missed skills')).toBeInTheDocument()
  expect(api.put).toHaveBeenCalledTimes(1)
}, 15000)
