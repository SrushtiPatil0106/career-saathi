import { afterEach, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { Jobs } from './index'
import { samplePosting } from './JobChecklist'
import api from '../api/client'

vi.mock('../api/client', () => ({default: {get:vi.fn(),post:vi.fn(),put:vi.fn(),delete:vi.fn()}}))
afterEach(() => { vi.restoreAllMocks(); vi.resetAllMocks() })

const role = 'Java Backend Developer'
const plan = {selected: role, profile: {dailyMinutes: 30}}
const item = {id:'report',career:role,createdAt:'2030-01-02T06:00:00Z',gaps:['SQL'],found:['Java'],hasPlan:true}
const task = {position:1,skill:'SQL',priority:'Required',minutes:45,firstDay:1,lastDay:2,completed:false,
  exercise:'Join two tables.',resourceUrl:'https://www.postgresql.org/docs/current/tutorial.html'}
const checklist = { ...item, dailyMinutes:30, remainingMinutes:45, studyDays:2, tasks:[task] }
const finished = {...checklist,remainingMinutes:0,studyDays:0,tasks:[{...task,firstDay:null,lastDay:null,completed:true}]}
const comparison = { ...item,mandatory:['Java','SQL'],preferred:[],mentioned:[],qualifications:[],experience:[],
  responsibilities:[],preparation:['Required · SQL','Prepare one project example.'] }

it('creates a local plan from an explicitly labelled practice example and checks tasks after the server accepts', async () => {
  const user = userEvent.setup()
  api.get.mockResolvedValue({data:[]})
  api.post.mockResolvedValue({data:{source:'RULE_BASED',comparison,plan:checklist}})
  api.put.mockResolvedValue({data:finished})
  render(<Jobs plan={plan}/>)
  expect(screen.getByRole('button',{name:'Analyse job description'})).toBeDisabled()
  await user.click(screen.getByRole('button',{name:'Try a sample posting'}))
  expect(screen.getByRole('textbox')).toHaveValue(samplePosting)
  await user.click(screen.getByRole('button',{name:'Analyse job description'}))
  const box = await screen.findByRole('checkbox',{name:'Complete SQL exercise'})
  expect(api.post.mock.calls[0][1]).toEqual({description:samplePosting, allowGemini:false})
  expect(screen.getByText(/2 study days at 30 min/)).toBeVisible()
  expect(screen.getByText(/Days 1–2/)).toBeVisible()
  expect(screen.getByRole('link',{name:'SQL resource'})).toHaveAttribute('href',task.resourceUrl)
  expect(screen.getByText('Prepare one project example.')).toBeVisible()
  await user.click(box)
  expect(api.put).toHaveBeenCalledWith('/placement/job/report/plan/1',{completed:true})
  expect(await screen.findByText(/Plan complete/)).toBeVisible()
  expect(box).toBeChecked()
  expect(screen.getByRole('progressbar')).toHaveAttribute('aria-valuenow','100')
})

it('reopens saved progress, keeps the last saved state on failure and removes a deleted plan', async () => {
  const user = userEvent.setup()
  api.get.mockResolvedValueOnce({data:[item]}).mockResolvedValueOnce({data:finished})
  api.put.mockRejectedValue(new Error('Offline.'))
  api.delete.mockResolvedValue({status:204})
  vi.spyOn(window,'confirm').mockReturnValue(true)
  render(<Jobs plan={plan}/>)
  await user.click(await screen.findByText(role))
  await user.click(screen.getByRole('button',{name:'Open preparation plan'}))
  expect(api.get).toHaveBeenCalledWith('/placement/job/report/plan')
  const box = await screen.findByRole('checkbox',{name:'Complete SQL exercise'})
  expect(box).toBeChecked()
  await user.click(box)
  expect(api.put).toHaveBeenCalledWith('/placement/job/report/plan/1',{completed:false})
  expect(await screen.findByRole('alert')).toHaveTextContent('Offline.')
  expect(box).toBeChecked()
  await user.click(screen.getByRole('button',{name:/Delete comparison/}))
  expect(api.delete).toHaveBeenCalledWith('/placement/history/report')
  expect(screen.queryByRole('region',{name:'Preparation plan'})).toBeNull()
})

it('does not offer empty plans for older comparisons or posts with no missing skills', async () => {
  const user = userEvent.setup()
  api.get.mockResolvedValue({data:[{...item,hasPlan:false}]})
  api.post.mockResolvedValue({data:{source:'RULE_BASED',comparison:{...comparison,gaps:[],preparation:['Check the original.']},
    plan:{...checklist,tasks:[]}}})
  render(<Jobs plan={plan}/>)
  await user.click(await screen.findByText(role))
  expect(screen.queryByRole('button',{name:'Open preparation plan'})).toBeNull()
  await user.type(screen.getByRole('textbox'),'Required skills include Java.')
  await user.click(screen.getByRole('button',{name:'Analyse job description'}))
  expect(await screen.findByText('Check the original.')).toBeVisible()
  expect(screen.queryByRole('region',{name:'Preparation plan'})).toBeNull()
})

it('keeps older checklists accessible beyond ten comparisons', async () => {
  const user = userEvent.setup()
  const recent = Array.from({length:10},(_,index) => ({...item,id:String(index)}))
  api.get.mockResolvedValueOnce({data:recent}).mockResolvedValueOnce({data:[{...item,career:'Data Analyst'}]})
  render(<Jobs plan={plan}/>)
  await user.click(await screen.findByRole('button',{name:'Show older comparisons'}))
  expect(api.get.mock.calls.at(-1)[1].params).toEqual({offset:10})
  expect(await screen.findByText('Data Analyst')).toBeVisible()
  expect(screen.getAllByText(role)).toHaveLength(10)
  expect(screen.queryByRole('button',{name:'Show older comparisons'})).toBeNull()
})
