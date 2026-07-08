-- // drop_plan_dates
-- Bỏ 2 mốc kế hoạch đơn — thay bằng lịch mốc cấu hình (mold_milestones).
ALTER TABLE molds DROP COLUMN IF EXISTS plan_mp_date;
ALTER TABLE molds DROP COLUMN IF EXISTS plan_inspect_date;
-- //@UNDO
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_inspect_date DATE;
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_mp_date DATE;
