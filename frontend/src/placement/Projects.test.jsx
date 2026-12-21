import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, it, vi } from 'vitest'
import api from '../api/client'
import { Projects } from './index'

vi.mock('../api/client', () => ({ default: {get:vi.fn(),put:vi.fn(),post:vi.fn()} }))

const sample = {
  id: 'java-backend-developer-main', title: 'Lab booking API', career: 'Java Backend Developer',
  stack:['Java','SQL'], problem:'Students need to book a slot.', features:['Check bookings'],
  database:'PostgreSQL', difficulty:'Intermediate', focus:'Test conflict handling.', milestones:['Create a table.'],
}
function mount(saved=[]) {
  const go=vi.fn()
  api.get.mockResolvedValueOnce({ data:{ ideas:[sample], saved } })
  render(<Projects plan={{selected:sample.career}} go={go}/>)
  return {go,user:userEvent.setup()}
}

it('passes only a saved proposal for the selected career to the mock interview', async () => {
  const {go,user}=mount([{...sample,id:'other',career:'Android Developer'}])
  api.put.mockResolvedValueOnce({data:[sample,{...sample,id:'other',career:'Android Developer'}]})
  const save=await screen.findByRole('button',{ name:'Save' })
  expect(screen.queryByText('Practise interview')).toBeNull()
  await user.click(save)
  expect(api.put).toHaveBeenCalledWith('/placement/projects/'+sample.id, {saved:true})
  await user.click(screen.getByRole('button',{name:'Saved projects (2)'}))
  await user.click(screen.getByRole('button',{name:'Practise interview'}))
  expect(go).toHaveBeenCalledWith('interview',{project:sample.title+' — '+sample.problem})
})

it('asks consent and does not claim a save if external generation falls back', async () => {
  const {user}=mount()
  api.post.mockResolvedValueOnce({data:{project:sample,source:'RULE_BASED',saved:false}})
  await user.click(await screen.findByText('Generate another idea with Gemini'))
  const submit=screen.getByRole('button',{name:'Generate and save'})
  expect(submit).toBeDisabled()
  const consent=screen.getByRole('checkbox')
  await user.click(consent)
  await user.click(submit)
  expect(api.post).toHaveBeenCalledWith('/placement/projects/generate',{difficulty:'Intermediate',allowGemini:true})
  expect(await screen.findByRole('status')).toHaveTextContent('No new project was saved')
  expect(consent).not.toBeChecked()
  expect(screen.getByRole('button',{name:'Saved projects (0)'})).toBeVisible()
})

it('opens saved proposals on successful generation', async () => {
  const {user}=mount()
  api.post.mockResolvedValueOnce({data:{project:{...sample,id:'gemini-one',title:'Bus tracker'},source:'GEMINI',saved:true}})
  await user.click(await screen.findByText('Generate another idea with Gemini'))
  await user.click(screen.getByRole('checkbox'))
  await user.click(screen.getByRole('button',{name:'Generate and save'}))
  expect(await screen.findByText('Bus tracker')).toBeVisible()
  expect(screen.getByText(/Gemini proposal$/)).toBeVisible()
})
