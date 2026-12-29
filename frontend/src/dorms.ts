type Facade = 'concrete' | 'blue' | 'red' | 'brick' | 'ochre' | 'classic' | 'stone' | 'yellow'

type Block = {
  x: number
  z: number
  width: number
  depth: number
  floors: number
  facade: Facade
  floorHeight?: number
  base?: number
  roof?: 'pitched' | 'red' | 'blue' | 'terrace'
  balconies?: boolean
  core?: boolean
}

export type Dorm = {
  id: string
  name: string
  address: string
  category: string
  description: string
  source: string
  blocks: Block[]
  podium?: [number, number, number, number]
  campus?: boolean
}

const block = (x: number, z: number, width: number, depth: number, floors: number,
  facade: Facade, details: Partial<Pick<Block, 'floorHeight' | 'base' | 'roof' | 'balconies' | 'core'>> = {}): Block =>
  ({ x, z, width, depth, floors, facade, ...details })

// Exterior studies based on the photographs in the Studentski centar catalog.
export const dorms: Dorm[] = [
  {
    id: 'karaburma', name: 'Karaburma',
    address: 'Mije Kovačevića 7b, Palilula', category: 'III (kule A i B)',
    description: 'Dve povezane kule sa čitaonicom i studentskim restoranom.',
    source: 'https://www.sc.rs/domovi/studentski-dom-karaburma', podium: [8.9, 3.7, 0, -0.6],
    blocks: [
      block(-2.14, -0.78, 3.3, 2.88, 15, 'concrete', { base: 1.09, floorHeight: 0.36 }),
      block(2.14, -0.43, 3.3, 2.88, 17, 'concrete', { base: 1.09, floorHeight: 0.36 }),
    ],
  },
  {
    id: 'studentski-grad', name: 'Studentski grad · Dom IV',
    address: 'Tošin bunar 141–157a (kampus), Novi Beograd', category: 'I',
    description: 'Dom u kampusu Studentski grad, prepoznatljiv po plavom liftovskom aneksu.',
    source: 'https://stari.sc.rs/javne_nabavke/dokumentacija/1055/u-36-20-konkursna-dokumentacija.pdf#page=51',
    blocks: [
      block(-2.45, 0, 4.87, 2.9, 5, 'blue', { balconies: true, roof: 'blue' }),
      block(2.58, -0.55, 4.5, 3.07, 5, 'concrete', { balconies: true, roof: 'blue' }),
      block(0.08, 0.49, 1.17, 2.46, 6, 'blue', { core: true }),
    ],
  },
  {
    id: '4-april', name: '4. april',
    address: 'Vojvode Stepe 320, Voždovac', category: 'I (blok A) · II (blok B)',
    description: 'Dom sa dva bloka u blizini FON-a i Fakulteta političkih nauka.',
    source: 'https://www.sc.rs/domovi/Cetvrti-April-Vozdovac',
    blocks: [
      block(-2.44, 0, 5.18, 2.96, 4, 'red', { floorHeight: 0.63, roof: 'red' }),
      block(2.55, -0.18, 4.6, 2.92, 4, 'red', { floorHeight: 0.63, roof: 'red' }),
      block(0.02, 0.12, 0.74, 2.55, 4, 'concrete', { floorHeight: 0.63, core: true }),
    ],
  },
  {
    id: 'kralj-aleksandar', name: 'Kralj Aleksandar I',
    address: 'Bulevar kralja Aleksandra 75, Zvezdara', category: 'I',
    description: 'Prvi studentski dom u Srbiji, otvoren 1928. kod Vukovog spomenika.',
    source: 'https://www.sc.rs/domovi/studentski-dom-kralj-aleksandar-prvi',
    blocks: [
      block(0, 0.09, 9.1, 3.05, 4, 'classic', { floorHeight: 0.77, roof: 'terrace' }),
      block(0, 1.0, 2.13, 1.7, 4, 'classic', { floorHeight: 0.77, roof: 'terrace' }),
      block(-3.7, -1.67, 1.7, 2.25, 4, 'classic', { floorHeight: 0.77, roof: 'terrace' }),
    ],
  },
  {
    id: 'kosutnjak', name: 'Košutnjak',
    address: 'Blagoja Parovića 156a, Čukarica', category: 'I (paviljoni A i B)',
    description: 'Dva paviljona u park-šumi Košutnjak, uz sportske terene na otvorenom.',
    source: 'https://www.sc.rs/domovi/studentski-dom-kosutnjak', campus: true,
    blocks: [
      block(-2.65, 0.66, 3.92, 2.49, 3, 'red', { floorHeight: 0.69, balconies: true }),
      block(2.28, -1.29, 4.25, 2.54, 3, 'red', { floorHeight: 0.69, balconies: true }),
    ],
  },
  {
    id: 'mika-mitrovic', name: 'Mika Mitrović',
    address: 'Kralja Vladimira 33, Voždovac', category: 'II',
    description: 'U prizemlju su apartmani prilagođeni studentima sa invaliditetom.',
    source: 'https://www.sc.rs/domovi/studentski-dom-mika-mitrovic-vozdovac',
    blocks: [
      block(0, 0.06, 8.7, 2.63, 3, 'red', { floorHeight: 0.67, balconies: true }),
      block(-3.8, 0.2, 1.4, 2.7, 3, 'concrete', { floorHeight: 0.67 }),
    ],
  },
  {
    id: 'patris-lumumba', name: 'Patris Lumumba',
    address: 'Ljubice Luković 1, Zvezdara', category: 'I (blokovi I i II) · II (VI) · III (IV i V) · IV (III)',
    description: 'Studentsko naselje sa šest blokova, restoranom i sportskim terenima.',
    source: 'https://www.sc.rs/domovi/studentski-dom-patris-lumumba-zvezdara', campus: true,
    blocks: [
      block(-3.00, 0.80, 2.34, 1.66, 4, 'brick'),
      block(0, 0.15, 2.31, 1.75, 5, 'brick'),
      block(3.0, 0.8, 2.34, 1.66, 4, 'brick'),
      block(-3.46, -1.8, 2.25, 1.65, 4, 'brick'),
      block(-0.04, -2.1, 2.29, 1.48, 4, 'brick'),
      block(3.38, -1.79, 2.25, 1.63, 4, 'brick'),
    ],
  },
  {
    id: 'rifat-burdzovic', name: 'Rifat Burdžović',
    address: 'Milana Rakića 77, Zvezdara', category: 'II (blokovi I, II, III i VI)',
    description: 'Dom sa studentskim restoranom i čitaonicom, blizu Zvezdarske šume.',
    source: 'https://www.sc.rs/domovi/studentski-dom-rifat-burdzovic', campus: true,
    blocks: [
      block(-2.55, 0.38, 2.84, 3.6, 3, 'brick', { roof: 'pitched' }),
      block(2.55, 0.56, 2.84, 3.6, 2, 'brick', { roof: 'pitched' }),
      block(-2.52, -2.26, 3.03, 1.77, 2, 'ochre', { roof: 'pitched' }),
      block(2.52, -2.15, 3.0, 1.84, 2, 'ochre', { roof: 'pitched' }),
    ],
  },
  {
    id: 'slobodan-penezic', name: 'Slobodan Penezić',
    address: 'Bana Ivaniša 13, Milana Grola 2 i 4, Zvezdara', category: 'II (paviljoni I, II i III)',
    description: 'Tri paviljona okružena zelenilom, sa terenima za sport na otvorenom.',
    source: 'https://www.sc.rs/domovi/studentski-dom-slobodan-penezic-zvezdara', campus: true,
    blocks: [
      block(-3.04, -0.65, 2.34, 2.45, 5, 'ochre'),
      block(-0.03, 0.6, 2.51, 2.89, 5, 'ochre'),
      block(3.1, -0.24, 2.34, 2.55, 5, 'ochre'),
    ],
  },
  {
    id: 'studentski-grad-1', name: 'Studentski grad · Dom I',
    address: 'Tošin bunar 143–145, Novi Beograd', category: 'I',
    description: 'U ovom domu su ambulanta Studentske poliklinike i hostel Studentski grad.',
    source: 'https://www.sc.rs/domovi/studentski-grad-dom-1',
    blocks: [
      block(-2.25, 0.26, 5.16, 2.74, 5, 'ochre', { balconies: true }),
      block(2.57, -0.57, 4.66, 2.93, 4, 'ochre', { balconies: true }),
      block(0.22, 0.27, 1.36, 2.6, 5, 'red', { core: true }),
    ],
  },
  {
    id: 'studentski-grad-2', name: 'Studentski grad · Dom II',
    address: 'Tošin bunar 147 (G krilo), Novi Beograd', category: 'I',
    description: 'U G krilu nalazi se kancelarija za izradu studentskih kartica.',
    source: 'https://www.sc.rs/studentske-kartice',
    blocks: [
      block(-2.45, 0.33, 4.36, 2.86, 5, 'concrete', { balconies: true }),
      block(2.48, -0.44, 4.38, 2.95, 5, 'concrete', { balconies: true }),
      block(0.03, 0.57, 1.48, 2.61, 7, 'stone', { core: true, floorHeight: 0.49 }),
    ],
  },
  {
    id: 'studentski-grad-3', name: 'Studentski grad · Dom III',
    address: 'Tošin bunar 155 (F krilo), Novi Beograd', category: 'I',
    description: 'Dom sa žuto-plavim detaljima na fasadi, jedan od četiri doma u kampusu.',
    source: 'https://posta.rs/lat/info/servisne-informacije.aspx?Item=1894',
    blocks: [
      block(-2.49, -0.25, 4.78, 2.85, 5, 'yellow', { balconies: true }),
      block(2.54, 0.28, 4.61, 2.86, 5, 'blue', { balconies: true }),
      block(0.07, 0.70, 1.30, 2.3, 6, 'blue', { core: true }),
    ],
  },
  {
    id: 'vera-blagojevic-1', name: 'Vera Blagojević I',
    address: '27. marta 48, Palilula', category: 'I',
    description: 'Dom u centru grada. Sobe imaju zasebna kupatila.',
    source: 'https://www.sc.rs/domovi/studentski-dom-vera-blagojevic',
    blocks: [
      block(0, -0.04, 8.65, 2.87, 5, 'stone', { floorHeight: 0.61, roof: 'terrace' }),
      block(3.1, -1.16, 2.38, 2.71, 5, 'stone', { floorHeight: 0.61, roof: 'terrace' }),
      block(-3.29, 0.81, 1.36, 1.28, 5, 'brick', { floorHeight: 0.61, core: true }),
    ],
  },
  {
    id: 'vera-blagojevic-2', name: 'Vera Blagojević II',
    address: 'Dalmatinska 37, Palilula', category: 'III',
    description: 'U blizini doma Vera Blagojević I, sa zajedničkim kupatilima po spratovima.',
    source: 'https://www.sc.rs/domovi/studentski-dom-vera-blagojevic',
    blocks: [
      block(-2.65, -0.44, 2.89, 4.01, 4, 'stone', { floorHeight: 0.64, roof: 'terrace' }),
      block(0.06, -1.53, 3.27, 1.8, 4, 'stone', { floorHeight: 0.64, roof: 'terrace' }),
      block(2.7, -0.11, 2.58, 4.30, 4, 'stone', { floorHeight: 0.64, roof: 'terrace' }),
    ],
  },
  {
    id: 'zarko-marinovic', name: 'Žarko Marinović',
    address: 'Cara Dušana 254, Zemun', category: 'IV',
    description: 'Manji dom u Zemunu sa studentskim restoranom i sportskim terenom.',
    source: 'https://www.sc.rs/domovi/studentski-dom-zarko-marinovic',
    blocks: [
      block(-2.64, 0.24, 2.70, 4.2, 3, 'stone', { floorHeight: 0.66, roof: 'terrace' }),
      block(1.6, -1.08, 6.12, 2.83, 4, 'classic', { floorHeight: 0.68, roof: 'terrace' }),
      block(3.14, 0.67, 2.17, 2.46, 3, 'classic', { core: true, floorHeight: 0.68 }),
    ],
  },
]

export function dormImage(dorm: Dorm) {
  return '/dorms/' + dorm.id + '.webp'
}
