import { expect, it, vi } from 'vitest'
import { render, screen, fireEvent } from '@testing-library/react'
import Insights from './index'
import api from '../api/client'
import { plusDays } from '../planner/common'

vi.mock('../api/client', () => ({ default: { get: vi.fn() } }))

const score = points => ({ date: '2027-03-14', points })
const week = (start, minutes) => ({
  days: Array.from({length: 7}, (_, i) => ({ date: plusDays(start, i), minutes: i ? 0 : minutes })),
  activeDays: minutes ? 1 : 0, minutes,
})
const empty = { career: 'Java Backend Developer', weeks: [week('2027-03-08', 0)], checks: [], review: [], interviews: {} }

it('reports a failed request and lets a first-time student retry and start practising', async () => {
  const go = vi.fn()
  api.get.mockRejectedValueOnce(new Error('Unavailable')).mockResolvedValueOnce({ data: empty })
  render(<Insights go={go}/>)
  expect(await screen.findByRole('alert')).toHaveTextContent('Unavailable')
  fireEvent.click(screen.getByRole('button', {name:'Try again'}))
  expect(await screen.findByText(/No time logged/)).toBeInTheDocument()
  expect(screen.queryByText(/previous 7 days/)).not.toBeInTheDocument()
  fireEvent.click(screen.getByRole('button', {name:'Open skill gaps'}))
  expect(go).toHaveBeenCalledWith('gaps')
}, 15000)

it('keeps comparisons within one activity, distinguishes zero scores and changes the selected period', async () => {
  api.get.mockResolvedValueOnce({ data: {
    ...empty, weeks: [week('2027-03-01', 20), week('2027-03-08', 90)],
    checks: [score(0), score(1)], review: [{ skill: 'SQL', missed: 2, attempts: 2 }],
    interviews: { HR: [score(8)], Technical: [score(6), score(4)] },
  } })
  render(<Insights go={vi.fn()}/>)
  expect(await screen.findByText(/1h 10m more/)).toBeInTheDocument()
  expect(screen.getByText('0/3')).toBeInTheDocument()
  expect(screen.getByText(/Revisit SQL/)).toBeInTheDocument()
  expect(screen.getByText('8/12')).toBeInTheDocument()
  fireEvent.click(screen.getByRole('button', {name:'Technical'}))
  expect(screen.getByText(/2 points lower/)).toBeInTheDocument()
  expect(screen.queryByText('8/12')).not.toBeInTheDocument()
  fireEvent.click(screen.getByRole('button', {name:/20m/}))
  expect(screen.queryByText(/previous 7 days/)).not.toBeInTheDocument()
  expect(screen.getByText(/20m logged/)).toBeInTheDocument()
}, 15000)
