-- // add_mold_plan_dates
-- Thử khuôn NMD: mốc ngày kế hoạch (hạn kiểm tra + hạn bàn giao/chạy MP) — suy đúng-kế-hoạch/bị-chậm.
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_inspect_date DATE;
ALTER TABLE molds ADD COLUMN IF NOT EXISTS plan_mp_date DATE;
-- //@UNDO
ALTER TABLE molds DROP COLUMN IF EXISTS plan_mp_date;
ALTER TABLE molds DROP COLUMN IF EXISTS plan_inspect_date;
