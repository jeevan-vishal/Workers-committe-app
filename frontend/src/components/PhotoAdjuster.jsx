import { useEffect, useRef, useState } from 'react'
import { RotateCw, X } from 'lucide-react'

const PREVIEW_SIZE = 280
const OUTPUT_SIZE = 360

function clampOffset(pos, z, rot, currentImg) {
  if (!currentImg) return { x: 0, y: 0 }
  const rw = rot % 180 === 0 ? currentImg.width : currentImg.height
  const rh = rot % 180 === 0 ? currentImg.height : currentImg.width
  const base = Math.max(PREVIEW_SIZE / rw, PREVIEW_SIZE / rh)
  const s = base * z
  const maxX = Math.max(0, (rw * s - PREVIEW_SIZE) / 2)
  const maxY = Math.max(0, (rh * s - PREVIEW_SIZE) / 2)
  return {
    x: Math.min(maxX, Math.max(-maxX, pos.x)),
    y: Math.min(maxY, Math.max(-maxY, pos.y)),
  }
}

function drawImageTo(ctx, img, size, zoom, rotation, offset) {
  const rw = rotation % 180 === 0 ? img.width : img.height
  const rh = rotation % 180 === 0 ? img.height : img.width
  const base = Math.max(PREVIEW_SIZE / rw, PREVIEW_SIZE / rh)
  const drawScale = base * zoom
  const ratio = size / PREVIEW_SIZE

  ctx.save()
  ctx.fillStyle = '#FFFFFF'
  ctx.fillRect(0, 0, size, size)
  ctx.translate(size / 2 + offset.x * ratio, size / 2 + offset.y * ratio)
  ctx.rotate((rotation * Math.PI) / 180)
  ctx.drawImage(
    img,
    (-img.width * drawScale / 2) * ratio,
    (-img.height * drawScale / 2) * ratio,
    img.width * drawScale * ratio,
    img.height * drawScale * ratio,
  )
  ctx.restore()
}

export default function PhotoAdjuster({ file, saving = false, onCancel, onSave }) {
  const canvasRef = useRef(null)
  const dragRef = useRef(null)
  const [img, setImg] = useState(null)
  const [zoom, setZoom] = useState(1)
  const [rotation, setRotation] = useState(0)
  const [offset, setOffset] = useState({ x: 0, y: 0 })
  const [loadError, setLoadError] = useState('')

  useEffect(() => {
    const url = URL.createObjectURL(file)
    const image = new Image()
    image.onload = () => {
      setImg(image)
      setLoadError('')
    }
    image.onerror = () => setLoadError('Could not read this image. Please choose a JPG or PNG photo.')
    image.src = url
    return () => URL.revokeObjectURL(url)
  }, [file])

  useEffect(() => {
    const canvas = canvasRef.current
    if (!canvas || !img) return
    const ctx = canvas.getContext('2d')
    drawImageTo(ctx, img, PREVIEW_SIZE, zoom, rotation, offset)

    ctx.save()
    ctx.beginPath()
    ctx.rect(0, 0, PREVIEW_SIZE, PREVIEW_SIZE)
    ctx.arc(PREVIEW_SIZE / 2, PREVIEW_SIZE / 2, PREVIEW_SIZE / 2 - 2, 0, Math.PI * 2, true)
    ctx.closePath()
    ctx.fillStyle = 'rgba(0, 0, 0, 0.45)'
    ctx.fill('evenodd')
    ctx.beginPath()
    ctx.arc(PREVIEW_SIZE / 2, PREVIEW_SIZE / 2, PREVIEW_SIZE / 2 - 2, 0, Math.PI * 2)
    ctx.lineWidth = 2
    ctx.strokeStyle = '#E8C77A'
    ctx.stroke()
    ctx.restore()
  }, [img, zoom, rotation, offset])

  function onPointerDown(e) {
    if (!img || saving) return
    e.currentTarget.setPointerCapture(e.pointerId)
    dragRef.current = {
      startX: e.clientX,
      startY: e.clientY,
      ox: offset.x,
      oy: offset.y,
      rectWidth: e.currentTarget.getBoundingClientRect().width || PREVIEW_SIZE,
    }
  }

  function onPointerMove(e) {
    if (!dragRef.current || !img || saving) return
    const ratio = PREVIEW_SIZE / dragRef.current.rectWidth
    const next = {
      x: dragRef.current.ox + (e.clientX - dragRef.current.startX) * ratio,
      y: dragRef.current.oy + (e.clientY - dragRef.current.startY) * ratio,
    }
    setOffset(clampOffset(next, zoom, rotation, img))
  }

  function onPointerEnd() {
    dragRef.current = null
  }

  function changeZoom(val) {
    const next = Number(val)
    setZoom(next)
    setOffset((prev) => clampOffset(prev, next, rotation, img))
  }

  function rotate90() {
    const nextRot = (rotation + 90) % 360
    setRotation(nextRot)
    setOffset((prev) => clampOffset(prev, zoom, nextRot, img))
  }

  function resetAll() {
    setZoom(1)
    setRotation(0)
    setOffset({ x: 0, y: 0 })
  }

  function handleSave() {
    if (!img || saving) return
    const out = document.createElement('canvas')
    out.width = OUTPUT_SIZE
    out.height = OUTPUT_SIZE
    const octx = out.getContext('2d')
    drawImageTo(octx, img, OUTPUT_SIZE, zoom, rotation, offset)
    out.toBlob((blob) => {
      if (blob) onSave(blob)
    }, 'image/jpeg', 0.85)
  }

  return (
    <div className="modal-overlay" onClick={() => !saving && onCancel()}>
      <div className="modal photo-adjuster-modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 style={{ margin: 0 }}>Adjust your photo</h3>
          <button type="button" className="modal-close" onClick={onCancel} disabled={saving} title="Close">
            <X size={18} />
          </button>
        </div>
        <p style={{ fontSize: 12, color: 'var(--color-text-muted)', margin: '0 0 12px', textAlign: 'center' }}>
          Drag photo to position your face, then zoom or rotate. Everything inside the circle will appear as your photo.
        </p>

        <div style={{ display: 'flex', justifyContent: 'center', marginBottom: 14 }}>
          <canvas
            ref={canvasRef}
            width={PREVIEW_SIZE}
            height={PREVIEW_SIZE}
            onPointerDown={onPointerDown}
            onPointerMove={onPointerMove}
            onPointerUp={onPointerEnd}
            onPointerCancel={onPointerEnd}
            style={{
              width: 'min(76vw, 280px)',
              height: 'min(76vw, 280px)',
              touchAction: 'none',
              cursor: img ? 'grab' : 'default',
              borderRadius: 14,
              background: '#0b1519',
              userSelect: 'none',
            }}
          />
        </div>

        {loadError && <p style={{ color: 'var(--color-danger)', fontSize: 12, textAlign: 'center' }}>{loadError}</p>}

        <div style={{ marginBottom: 12 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, fontWeight: 600, marginBottom: 4 }}>
            <span>Zoom</span>
            <span>{zoom.toFixed(2)}×</span>
          </div>
          <input
            type="range"
            min="1"
            max="3"
            step="0.01"
            value={zoom}
            disabled={!img || saving}
            onChange={(e) => changeZoom(e.target.value)}
            aria-label="Zoom photo"
            style={{ width: '100%', cursor: 'pointer' }}
          />
        </div>

        <div style={{ display: 'flex', gap: 8, justifyContent: 'center', marginBottom: 14 }}>
          <button type="button" className="btn btn-outline" style={{ fontSize: 13, padding: '8px 14px' }} onClick={rotate90} disabled={!img || saving}>
            <RotateCw size={14} style={{ verticalAlign: '-2px', marginRight: 4 }} /> Rotate
          </button>
          <button type="button" className="btn btn-outline" style={{ fontSize: 13, padding: '8px 14px' }} onClick={resetAll} disabled={!img || saving}>
            Reset
          </button>
        </div>

        <div style={{ display: 'flex', gap: 8 }}>
          <button type="button" className="btn btn-outline" style={{ flex: 1 }} onClick={onCancel} disabled={saving}>
            Cancel
          </button>
          <button type="button" className="btn btn-primary" style={{ flex: 2 }} onClick={handleSave} disabled={!img || saving || !!loadError}>
            {saving ? 'Saving...' : 'Save Photo'}
          </button>
        </div>
      </div>
    </div>
  )
}
