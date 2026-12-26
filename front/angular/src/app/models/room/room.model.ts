export interface Room {

    id?: number;
    numeroChambre: number;
    etat: string;
    type: string;
    prix: number;
    description: string;

    capacity?: number;
    areaSqm?: number;
    bed?: string;
    roomView?: string;
    amenities?: string;
    photos: string[];
}
