// Keep task identities and progress separate from dated chunks of unfinished work.
export function studySessions(tasks) {
  return tasks.flatMap(task => {
    if (task.sessions?.length) return task.sessions.map((block, i) => ({
      ...task, date: block.date, ready: i === 0 && task.ready,
      sessionMinutes: block.minutes, part: i + 1, parts: task.sessions.length,
    }))
    // Completed and paused tasks have no planned sessions.
    return [{ ...task, sessionMinutes: task.remainingMinutes ?? task.minutes, part: 1, parts: 1 }]
  })
}

export function pendingTime(rows) {
  return rows.reduce((total, row) => total + (row.completed ? 0 : row.sessionMinutes), 0)
}
