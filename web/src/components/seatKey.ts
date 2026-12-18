export function seatKey(sectionCode: string, rowLabel: string, seatNumber: number): string {
  return sectionCode + ':' + rowLabel + ':' + seatNumber;
}
