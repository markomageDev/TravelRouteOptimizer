-- Add search_hotels column to locations table
ALTER TABLE locations
ADD COLUMN search_hotels boolean NOT NULL DEFAULT false;

