import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import { ArrowLeft, DoorOpen, Image, Pencil, Upload } from 'lucide-react'
import { isPreview } from './authApi'
import { demoDormOptions, dormName } from './dormOptions'
import { RoomPhotoGallery } from './RoomPhotoGallery'
import {
  deleteRoomPhoto, loadCurrentRoom, loadDorms, loadRoomPhotos, saveRoom, updateRoom, uploadRoomPhoto,
  type DormOption, type Room, type RoomInput, type RoomPhoto,
} from './roomApi'
import './room.css'

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function RoomForm({ dorms, initialRoom, onSave, onCancel }: {
  dorms: DormOption[]
  initialRoom: Room | null
  onSave: (input: RoomInput) => Promise<void>
  onCancel?: () => void
}) {
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (saving) return
    const data = new FormData(event.currentTarget)
    const brojSobe = String(data.get('brojSobe') ?? '').trim()
    if (!brojSobe) {
      setError('Unesi broj sobe.')
      return
    }
    setError('')
    setSaving(true)
    try {
      await onSave({
        domId: Number(data.get('domId')),
        brojSobe,
        brojKreveta: Number(data.get('brojKreveta')),
        opis: String(data.get('opis') ?? '').trim(),
      })
    } catch (failure) {
      setError(errorMessage(failure, 'Soba nije sačuvana. Pokušaj ponovo.'))
    } finally {
      setSaving(false)
    }
  }

  const missingDorm = initialRoom && !dorms.some((dorm) => dorm.id === initialRoom.domId)
  if (!dorms.length && !initialRoom) return <p className="room-muted">Trenutno nema domova za izbor.</p>

  return (
    <form className="room-form" onSubmit={submit}>
      {error && <p className="form-message error" role="alert">{error}</p>}
      <fieldset disabled={saving}>
        <label>
          Studentski dom
          <select name="domId" defaultValue={initialRoom?.domId ?? ''} required>
            <option value="" disabled>Izaberi dom</option>
            {missingDorm && <option value={initialRoom.domId}>Trenutni dom #{initialRoom.domId}</option>}
            {dorms.map((dorm) => <option value={dorm.id} key={dorm.id}>{dormName(dorm)}</option>)}
          </select>
        </label>
        <div className="room-field-pair">
          <label>
            Broj sobe
            <input name="brojSobe" defaultValue={initialRoom?.brojSobe ?? ''} required placeholder="npr. 205" />
          </label>
          <label>
            Broj kreveta
            <input name="brojKreveta" defaultValue={initialRoom?.brojKreveta ?? ''}
              type="number" min="1" step="1" required />
          </label>
        </div>
        <label>
          <span>Opis <span className="room-muted">(opciono)</span></span>
          <textarea name="opis" defaultValue={initialRoom?.opis ?? ''}
            rows={3} placeholder="npr. Soba gleda na dvorište." />
        </label>
        <div className="room-form-actions">
          <button className="button button-primary" type="submit">
            {saving ? 'Čuvanje…' : initialRoom ? 'Sačuvaj izmene' : 'Sačuvaj sobu'}
          </button>
          {onCancel && <button className="button button-outline" type="button" onClick={onCancel}>Otkaži</button>}
        </div>
      </fieldset>
    </form>
  )
}

function RoomPhotos({ studentId }: { studentId: number }) {
  const [photos, setPhotos] = useState<RoomPhoto[]>([])
  const [loading, setLoading] = useState(!isPreview)
  const [loadError, setLoadError] = useState('')
  const [uploadError, setUploadError] = useState('')
  const [uploading, setUploading] = useState(false)
  const [pendingDelete, setPendingDelete] = useState<RoomPhoto | null>(null)
  const [deleting, setDeleting] = useState(false)
  const [deleteError, setDeleteError] = useState('')
  const [notice, setNotice] = useState('')
  const [revision, setRevision] = useState(0)
  const demoUrls = useRef(new Set<string>())
  const demoPhotoId = useRef(1)
  const fileInput = useRef<HTMLInputElement>(null)
  const addPhotoButton = useRef<HTMLButtonElement>(null)
  const deleteDialog = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const urls = demoUrls.current
    return () => urls.forEach((url) => URL.revokeObjectURL(url))
  }, [])

  useEffect(() => {
    if (isPreview) return
    let active = true
    setLoading(true)
    setLoadError('')
    loadRoomPhotos()
      .then((items) => { if (active) setPhotos(items) })
      .catch((failure) => {
        if (active) setLoadError(errorMessage(failure, 'Fotografije trenutno nisu dostupne.'))
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [revision])

  async function addPhoto(event: ChangeEvent<HTMLInputElement>) {
    const file = event.currentTarget.files?.[0]
    event.currentTarget.value = ''
    if (!file || uploading || deleting) return
    setUploadError('')
    setNotice('')
    const format = /\.png$/i.test(file.name) ? 'image/png' : /\.jpe?g$/i.test(file.name) ? 'image/jpeg' : null
    if (!format) {
      setUploadError('Izaberi fotografiju u JPG ili PNG formatu.')
      return
    }
    if (file.size > 2 * 1024 * 1024) {
      setUploadError('Fotografija može da ima najviše 2 MB.')
      return
    }

    setUploading(true)
    try {
      if (isPreview) {
        const url = URL.createObjectURL(file)
        demoUrls.current.add(url)
        const id = demoPhotoId.current++
        setPhotos((items) => [...items, { id, url }])
        setNotice('Fotografija je dodata u probni prikaz.')
      } else {
        const upload = file.type === format ? file : new File([file], file.name, { type: format })
        await uploadRoomPhoto(upload, studentId)
        setNotice('Fotografija je otpremljena.')
        setLoading(true)
        setRevision((value) => value + 1)
      }
    } catch (failure) {
      setUploadError(errorMessage(failure, 'Fotografija nije otpremljena.'))
    } finally {
      setUploading(false)
    }
  }

  function askToDelete(photo: RoomPhoto) {
    setPendingDelete(photo)
    setDeleteError('')
    setUploadError('')
    setNotice('')
    deleteDialog.current?.showModal()
  }

  async function confirmDelete() {
    if (!pendingDelete || deleting) return
    const { id, url } = pendingDelete
    setDeleting(true)
    setDeleteError('')
    try {
      if (isPreview) {
        URL.revokeObjectURL(url)
        demoUrls.current.delete(url)
      } else {
        await deleteRoomPhoto(id, studentId)
      }
      setPhotos((items) => items.filter((photo) => photo.id !== id))
      deleteDialog.current?.close()
      setNotice('Fotografija je obrisana.')
      requestAnimationFrame(() => addPhotoButton.current?.focus())
    } catch (failure) {
      setDeleteError(errorMessage(failure, 'Fotografija nije obrisana.'))
    } finally {
      setDeleting(false)
    }
  }

  return (
    <>
      {loadError && <p className="form-message error" role="alert">{loadError}</p>}
      {uploadError && <p className="form-message error" role="alert">{uploadError}</p>}
      {notice && <p className="form-message success" role="status">{notice}</p>}
      {loading && <p className="room-muted" role="status">Učitavanje fotografija…</p>}
      {photos.length > 0 && (
        <RoomPhotoGallery photos={photos} label="Fotografije moje sobe" onDelete={askToDelete}
          deleteDisabled={loading || uploading || deleting} />
      )}
      {!loading && !loadError && photos.length === 0 &&
        <p className="room-photo-empty">Još nema fotografija sobe.</p>}
      <div className="room-photo-actions">
        <input ref={fileInput} type="file" accept=".jpg,.jpeg,.png,image/jpeg,image/png" hidden
          aria-label="Izaberi fotografiju sobe" onChange={addPhoto} />
        <button ref={addPhotoButton} type="button" className="button button-outline" disabled={uploading || deleting}
          onClick={() => fileInput.current?.click()}>
          <Upload size={16} aria-hidden="true" /> {uploading ? 'Otpremanje…' : 'Dodaj fotografiju'}
        </button>
        {!isPreview && (loadError || photos.length > 0) &&
          <button type="button" className="button button-outline" disabled={loading || uploading || deleting}
            onClick={() => setRevision((value) => value + 1)}>Osveži prikaz</button>}
      </div>
      <p className="room-muted room-photo-hint">JPG ili PNG, do 2 MB.</p>
      <dialog ref={deleteDialog} className="room-photo-dialog" aria-labelledby="room-photo-delete-title"
        onCancel={(event) => { if (deleting) event.preventDefault() }}
        onClose={() => setPendingDelete(null)}>
        <div className="dialog-body">
          <h2 id="room-photo-delete-title">Obriši fotografiju?</h2>
          <p>Fotografija će biti uklonjena iz galerije sobe.</p>
          {deleteError && <p className="form-message error" role="alert">{deleteError}</p>}
          <div className="room-photo-actions">
            <button type="button" className="button button-outline" autoFocus disabled={deleting}
              onClick={() => deleteDialog.current?.close()}>Otkaži</button>
            <button type="button" className="button room-photo-confirm-delete" disabled={deleting}
              onClick={confirmDelete}>{deleting ? 'Brisanje…' : 'Obriši fotografiju'}</button>
          </div>
        </div>
      </dialog>
    </>
  )
}

export function RoomScreen({ studentId, demoRoom, onDemoRoomSave }: {
  studentId: number
  demoRoom: Room | null
  onDemoRoomSave: (room: Room) => void
}) {
  const [remoteRoom, setRemoteRoom] = useState<Room | null>(null)
  const room = isPreview ? demoRoom : remoteRoom
  const [dorms, setDorms] = useState<DormOption[]>(isPreview ? demoDormOptions : [])
  const [loading, setLoading] = useState(!isPreview)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(false)
  const [notice, setNotice] = useState('')
  const [revision, setRevision] = useState(0)

  useEffect(() => {
    if (isPreview) return
    let active = true
    setLoading(true)
    setError('')
    Promise.all([loadCurrentRoom(), loadDorms()])
      .then(([currentRoom, availableDorms]) => {
        if (active) {
          setRemoteRoom(currentRoom)
          setDorms(availableDorms)
        }
      })
      .catch((failure) => {
        if (active) setError(errorMessage(failure, 'Podaci o sobi trenutno nisu dostupni.'))
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [revision])

  const dorm = dorms.find((option) => option.id === room?.domId)

  async function save(input: RoomInput) {
    if (isPreview) onDemoRoomSave({ id: room?.id ?? 1, ...input })
    else setRemoteRoom(room ? await updateRoom(input, studentId) : await saveRoom(input, studentId))
    setNotice(room ? 'Izmene su sačuvane.' : 'Soba je sačuvana.')
    setEditing(false)
  }

  return (
    <section className="room-screen" aria-labelledby="room-title">
      <a className="back-link" href="#profil"><ArrowLeft size={16} aria-hidden="true" /> Moj profil</a>
      <h1 id="room-title">Moja soba</h1>
      {isPreview && <p className="room-muted room-demo">Probni prikaz. Podaci o sobi važe dok si u probnom profilu.</p>}
      {loading ? <p className="room-muted" role="status">Učitavanje sobe…</p> : error ? (
        <>
          <p className="form-message error" role="alert">{error}</p>
          <button type="button" className="button button-outline"
            onClick={() => setRevision((value) => value + 1)}>Pokušaj ponovo</button>
        </>
      ) : (
        <div className="room-grid">
          <section className="room-card" aria-labelledby="room-details">
            <div className="room-card-header">
              <h2 id="room-details"><DoorOpen size={21} aria-hidden="true" />
                {editing ? 'Izmeni sobu' : room ? 'Trenutna soba' : 'Evidentiraj sobu'}
              </h2>
              {room && !editing && (
                <button className="button button-outline" type="button" onClick={() => {
                  setNotice('')
                  setEditing(true)
                }}>
                  <Pencil size={16} aria-hidden="true" /> Izmeni sobu
                </button>
              )}
            </div>
            {notice && <p className="form-message success" role="status">{notice}</p>}
            {room && !editing ? (
              <dl className="room-details">
                <div><dt>Studentski dom</dt><dd>{dorm ? dormName(dorm) : `Dom #${room.domId}`}</dd></div>
                {dorm?.kategorija && <div><dt>Kategorija</dt><dd>{dorm.kategorija}</dd></div>}
                <div><dt>Broj sobe</dt><dd>{room.brojSobe}</dd></div>
                <div><dt>Broj kreveta</dt><dd>{room.brojKreveta}</dd></div>
                {room.opis && <div><dt>Opis</dt><dd>{room.opis}</dd></div>}
              </dl>
            ) : (
              <RoomForm dorms={dorms} initialRoom={room} onSave={save}
                onCancel={editing ? () => setEditing(false) : undefined} />
            )}
          </section>
          <section className="room-card" aria-labelledby="room-photos">
            <h2 id="room-photos"><Image size={21} aria-hidden="true" />Fotografije</h2>
            {room ? <RoomPhotos key={room.id} studentId={studentId} /> :
              <p className="room-photo-empty">Sačuvaj sobu da otključaš dodavanje fotografija.</p>}
          </section>
        </div>
      )}
    </section>
  )
}
