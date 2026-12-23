import { beforeEach, expect, it, vi } from 'vitest'
import { act, fireEvent, render, screen } from '@testing-library/react'
import api from '../api/client'
import { Interview } from './index'
import PracticeTimer from './PracticeTimer'

vi.mock('../api/client', () => ({default:{get:vi.fn(),post:vi.fn()}}))
const plan = {selected:'Java Backend Developer'}
const session = {id:'abc',career:plan.selected,mode:'Project',startedAt:'2026-02-04T11:00:00Z',completed:0,points:0}
const question = {topic:'Design',prompt:'Which approach would you choose?',criteria:[]}
const active = {session,question,answers:[],questionSource:'RULE_BASED'}

beforeEach(() => { vi.resetAllMocks() })

it('passes the project as a proposal, with both Gemini options off when no key is available',async () => {
  api.get.mockResolvedValueOnce({data:[]}).mockResolvedValueOnce({data:{geminiConfigured:false}})
  api.post.mockResolvedValueOnce({data:active})
  render(<Interview plan={plan} practiceProject="Lab booking API"/>)
  expect(await screen.findByLabelText(/Project name/)).toHaveValue('Lab booking API')
  expect(screen.getByLabelText(/This project is a proposal/)).toBeChecked()
  fireEvent.click(screen.getByRole('button',{name:'Start interview'}))
  expect(await screen.findByText('Questions from the local bank')).toBeVisible()
  expect(api.post).toHaveBeenCalledWith('/coach/interviews',
    {mode:'Project',detail:'Proposed project: Lab booking API',consent:false})
  expect(screen.queryByRole('checkbox')).toBeNull()
})

it('separates permission for questions from feedback and resets consent on editing',async () => {
  api.get.mockResolvedValueOnce({data:[]}).mockResolvedValueOnce({data:{geminiConfigured:true}})
  api.post.mockResolvedValueOnce({data:{...active,questionSource:'GEMINI'}})
  render(<Interview plan={plan}/>)
  const generation = await screen.findByLabelText(/Let Google Gemini write/)
  expect(generation).not.toBeChecked()
  fireEvent.click(generation)
  fireEvent.click(screen.getByRole('button',{name:/Résumé/}))
  expect(generation).not.toBeChecked()
  fireEvent.click(generation)
  fireEvent.change(screen.getByLabelText('One résumé bullet'),{target:{value:'Built my first API'}})
  expect(generation).not.toBeChecked()
  fireEvent.click(generation)
  fireEvent.click(screen.getByRole('button',{name:'Start interview'}))
  expect(await screen.findByText('Questions by Gemini')).toBeVisible()
  expect(api.post).toHaveBeenCalledWith('/coach/interviews',
    {mode:'Résumé',detail:'Built my first API',consent:true})
  const review = screen.getByLabelText(/Allow Google Gemini to review/)
  expect(review).not.toBeChecked()
  fireEvent.click(review)
  fireEvent.change(screen.getByLabelText('Your answer'),{target:{value:'Here is my answer'}})
  expect(review).not.toBeChecked()
})

it('keeps the 90 second timer optional and never submits an answer on expiry', () => {
  vi.useFakeTimers()
  try {
    const submit=vi.fn(e=>e.preventDefault())
    render(<form onSubmit={submit}><PracticeTimer/></form>)
    const click=name=>fireEvent.click(screen.getByRole('button',{name}))
    click('Start timer')
    act(()=>vi.advanceTimersByTime(10_000))
    click('Pause')
    act(()=>vi.advanceTimersByTime(2000))
    expect(screen.getByRole('timer')).toHaveTextContent('1:20')
    click('Resume timer')
    act(()=>vi.advanceTimersByTime(80_000))
    expect(screen.getByRole('timer')).toHaveTextContent('0:00')
    expect(screen.getByRole('status')).toHaveTextContent('Keep writing')
    click('Reset')
    expect(screen.getByRole('timer')).toHaveTextContent('1:30')
    expect(submit).not.toHaveBeenCalled()
  } finally { vi.useRealTimers() }
})

it('starts a résumé draft with fresh permissions and lets the student edit the excerpt',async () => {
  api.get.mockResolvedValueOnce({data:[]}).mockResolvedValueOnce({data:{geminiConfigured:true}})
  render(<Interview plan={plan} practiceBullet="I built a timetable application."/>)
  const draft=await screen.findByLabelText('One résumé bullet')
  expect(draft).toHaveValue('I built a timetable application.')
  expect(screen.getByLabelText(/Let Google Gemini write/)).not.toBeChecked()
  fireEvent.change(draft,{target:{value:'I tested the timetable.'}})
  expect(draft).toHaveValue('I tested the timetable.')
  expect(api.post).not.toHaveBeenCalled()
})
