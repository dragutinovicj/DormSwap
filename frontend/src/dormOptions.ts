import type { DormOption } from './roomApi'

export const demoDormOptions: DormOption[] = [
  { id: 1, naziv: 'Studentski grad', oznakaBloka: 'Dom I', kategorija: 'I' },
  { id: 2, naziv: 'Studentski grad', oznakaBloka: 'Dom II', kategorija: 'I' },
  { id: 3, naziv: 'Karaburma', oznakaBloka: null, kategorija: 'III' },
]

export function dormName(dorm: DormOption) {
  return dorm.oznakaBloka ? `${dorm.naziv} · ${dorm.oznakaBloka}` : dorm.naziv
}
