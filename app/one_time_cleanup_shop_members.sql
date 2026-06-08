-- One-time data cleanup for existing shop/member inconsistencies.
-- Target issues:
-- 1) email-like values in public.shop_members.display_name
-- 2) missing owner rows in public.shop_members for public.shops.owner_user_id
-- 3) owner rows present but with incorrect role/status
--
-- Run this in Supabase SQL Editor as a privileged role (service role / postgres).

BEGIN;

-- Snapshot counts before changes.
SELECT
    COUNT(*) FILTER (
        WHERE sm.display_name ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$'
    ) AS email_like_display_name_rows,
    COUNT(*) FILTER (
        WHERE owner_member.id IS NULL
    ) AS shops_missing_owner_member
FROM public.shops s
LEFT JOIN public.shop_members owner_member
    ON owner_member.shop_id = s.id
   AND owner_member.user_id = s.owner_user_id
LEFT JOIN public.shop_members sm
    ON sm.shop_id = s.id;

-- Build a temp lookup of clean names from auth metadata.
CREATE TEMP TABLE tmp_user_names ON COMMIT DROP AS
SELECT
    u.id AS user_id,
    NULLIF(
        BTRIM(
            COALESCE(
                NULLIF(u.raw_user_meta_data ->> 'full_name', ''),
                NULLIF(
                    CONCAT_WS(
                        ' ',
                        NULLIF(u.raw_user_meta_data ->> 'first_name', ''),
                        NULLIF(u.raw_user_meta_data ->> 'last_name', '')
                    ),
                    ''
                ),
                NULLIF(u.raw_user_meta_data ->> 'name', ''),
                NULLIF(u.raw_user_meta_data ->> 'display_name', '')
            )
        ),
        ''
    ) AS clean_name
FROM auth.users u;

-- 1a) Replace email-like display_name with metadata-backed real names when available.
UPDATE public.shop_members sm
SET display_name = tun.clean_name
FROM tmp_user_names tun
WHERE sm.user_id = tun.user_id
  AND sm.display_name ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$'
  AND tun.clean_name IS NOT NULL;

-- 1b) If still email-like (no metadata name found), null it out.
UPDATE public.shop_members sm
SET display_name = NULL
WHERE sm.display_name ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$';

-- 2) Backfill missing owner membership rows.
INSERT INTO public.shop_members (
    shop_id,
    user_id,
    role,
    membership_status,
    added_by,
    joined_at,
    removed_at,
    display_name
)
SELECT
    s.id AS shop_id,
    s.owner_user_id AS user_id,
    'owner' AS role,
    'active' AS membership_status,
    NULL::uuid AS added_by,
    NOW() AS joined_at,
    NULL::timestamptz AS removed_at,
    tun.clean_name AS display_name
FROM public.shops s
LEFT JOIN public.shop_members sm
    ON sm.shop_id = s.id
   AND sm.user_id = s.owner_user_id
LEFT JOIN tmp_user_names tun
    ON tun.user_id = s.owner_user_id
WHERE sm.id IS NULL
ON CONFLICT (shop_id, user_id) DO NOTHING;

-- 3) Ensure owner memberships are active and role=owner.
UPDATE public.shop_members sm
SET
    role = 'owner',
    membership_status = 'active',
    removed_at = NULL,
    display_name = COALESCE(sm.display_name, tun.clean_name)
FROM public.shops s
LEFT JOIN tmp_user_names tun
    ON tun.user_id = s.owner_user_id
WHERE sm.shop_id = s.id
  AND sm.user_id = s.owner_user_id
  AND (
      sm.role IS DISTINCT FROM 'owner'
      OR sm.membership_status IS DISTINCT FROM 'active'
      OR sm.removed_at IS NOT NULL
      OR (sm.display_name IS NULL AND tun.clean_name IS NOT NULL)
  );

-- Post-check summary.
SELECT
    COUNT(*) FILTER (
        WHERE sm.display_name ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$'
    ) AS remaining_email_like_display_name_rows,
    COUNT(*) FILTER (
        WHERE owner_member.id IS NULL
    ) AS remaining_shops_missing_owner_member
FROM public.shops s
LEFT JOIN public.shop_members owner_member
    ON owner_member.shop_id = s.id
   AND owner_member.user_id = s.owner_user_id
LEFT JOIN public.shop_members sm
    ON sm.shop_id = s.id;

COMMIT;

-- Optional manual checks:
-- 1) Any shops still missing owner membership row?
-- SELECT s.id, s.name, s.owner_user_id
-- FROM public.shops s
-- LEFT JOIN public.shop_members sm
--   ON sm.shop_id = s.id AND sm.user_id = s.owner_user_id
-- WHERE sm.id IS NULL;
--
-- 2) Any display_name still email-like?
-- SELECT id, shop_id, user_id, display_name
-- FROM public.shop_members
-- WHERE display_name ~* '^[^@\s]+@[^@\s]+\.[^@\s]+$';

