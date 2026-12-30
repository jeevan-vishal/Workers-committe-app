import { useState } from 'react'
import { Trash2 } from 'lucide-react'

export function useBulkDelete(items) {
  const [rawSelectedIds, setRawSelectedIds] = useState(() => new Set())
  const [deleting, setDeleting] = useState(false)

  const validIds = new Set(items.map((it) => it.id))
  const selectedIds = new Set([...rawSelectedIds].filter((id) => validIds.has(id)))
  const selectedCount = selectedIds.size
  const allSelected = items.length > 0 && selectedCount === items.length

  function toggleOne(id) {
    setRawSelectedIds((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  function toggleAll() {
    setRawSelectedIds(allSelected ? new Set() : new Set(items.map((it) => it.id)))
  }

  function drop(id) {
    setRawSelectedIds((prev) => {
      const next = new Set(prev)
      next.delete(id)
      return next
    })
  }

  async function removeSelected({ itemNoun = 'items', deleteFn, reload }) {
    const ids = [...selectedIds]
    if (!ids.length || deleting) return null
    const msg = allSelected
      ? `Delete ALL ${ids.length} ${itemNoun} at once? This cannot be undone.`
      : `Delete ${ids.length} selected ${itemNoun}? This cannot be undone.`
    if (!window.confirm(msg)) return null
    setDeleting(true)
    const failedIds = []
    for (const id of ids) {
      try {
        await deleteFn(id)
      } catch {
        failedIds.push(id)
      }
    }
    setRawSelectedIds(new Set(failedIds))
    setDeleting(false)
    if (reload) await Promise.resolve().then(() => reload()).catch(() => {})
    return { total: ids.length, deleted: ids.length - failedIds.length, failed: failedIds.length }
  }

  return { selectedIds, selectedCount, allSelected, deleting, toggleOne, toggleAll, drop, removeSelected }
}

export default function BulkDeleteBar({ total, selectedCount, allSelected, deleting, onToggleAll, onDelete, hideSelectAll = false }) {
  if (!total) return null
  return (
    <div className="card bulk-delete-bar" style={{ display: 'flex', alignItems: 'center', justifyContent: hideSelectAll ? 'flex-end' : 'space-between', gap: 10, flexWrap: 'wrap', padding: '10px 14px' }}>
      {!hideSelectAll && (
        <label style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer', fontSize: 13, fontWeight: 600 }}>
          <input
            type="checkbox"
            aria-label="Select all"
            checked={allSelected}
            ref={(el) => { if (el) el.indeterminate = selectedCount > 0 && !allSelected }}
            onChange={onToggleAll}
            disabled={deleting}
          />
          Select all ({total})
        </label>
      )}
      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
        {selectedCount > 0 && (
          <span className="bulk-selected-count" style={{ fontSize: 12, color: 'var(--color-text-muted)' }}>{selectedCount} selected</span>
        )}
        <button
          type="button"
          className="btn btn-outline bulk-delete-btn"
          style={{ fontSize: 12, padding: '6px 10px', color: selectedCount ? 'var(--color-danger)' : undefined }}
          disabled={selectedCount === 0 || deleting}
          onClick={onDelete}
        >
          <Trash2 size={13} style={{ verticalAlign: '-2px', marginRight: 4 }} />
          {deleting ? 'Deleting...' : !hideSelectAll && allSelected && selectedCount > 0 ? `Delete All (${selectedCount})` : `Delete Selected (${selectedCount})`}
        </button>
      </div>
    </div>
  )
}
