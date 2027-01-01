export const starLevels = [5, 4, 3, 2, 1] as const;
export type StarRating = (typeof starLevels)[number];

export interface FacilityReviewResponse {
  id: number;
  facilityId: number;
  facilityName: string;
  citizenId?: string | null;
  rating: StarRating;
  comment: string | null;
  createdAt: string;
  updatedAt: string | null;
}

export interface ReviewEligibility {
  eligible: boolean;
  alreadyReviewed: boolean;
  reviewId: number | null;
  reason: string | null;
}

export interface ReviewInput {
  rating: StarRating;
  comment: string | null;
}

export interface RatingResponse {
  facilityId: number;
  averageRating: number | null;
  totalReviews: number;
}

export type PublicReview = Pick<FacilityReviewResponse, 'id' | 'rating' | 'comment' | 'createdAt'>;
export type ReviewOrder = 'newest' | 'oldest' | 'highest' | 'lowest';

export function reviewSummary(facilityId: number, rows: PublicReview[]): RatingResponse {
  return {
    facilityId,
    averageRating: rows.length
      ? rows.reduce((sum, row) => sum + row.rating, 0) / rows.length
      : null,
    totalReviews: rows.length,
  };
}

export function sortedReviews(rows: PublicReview[], stars: StarRating | null, order: ReviewOrder) {
  return rows
    .filter((r) => stars === null || r.rating === stars)
    .sort((a, b) => {
      const newest = b.createdAt.localeCompare(a.createdAt) || b.id - a.id;
      switch (order) {
        case 'newest':
          return newest;
        case 'oldest':
          return -newest;
        case 'highest':
          return b.rating - a.rating || newest;
        case 'lowest':
          return a.rating - b.rating || newest;
      }
    });
}
