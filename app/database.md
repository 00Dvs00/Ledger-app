\-- ============================================================================

\-- KHATA LEDGER APP - CORRECTED DATABASE SCHEMA

\-- ============================================================================



DROP TABLE IF EXISTS public.transactions CASCADE;

DROP TABLE IF EXISTS public.sync\_operations CASCADE;

DROP TABLE IF EXISTS public.audit\_logs CASCADE;

DROP TABLE IF EXISTS public.shop\_invites CASCADE;

DROP TABLE IF EXISTS public.device\_sessions CASCADE;

DROP TABLE IF EXISTS public.customers CASCADE;

DROP TABLE IF EXISTS public.shop\_members CASCADE;

DROP TABLE IF EXISTS public.shops CASCADE;



\-- STEP 1 — CREATE SHOPS TABLE

CREATE TABLE public.shops (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; name text NOT NULL,

&#x20; owner\_user\_id uuid NOT NULL,

&#x20; status text NOT NULL DEFAULT 'active'::text CHECK (status = ANY (ARRAY\['active'::text, 'inactive'::text])),

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; updated\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT shops\_pkey PRIMARY KEY (id)

);



\-- STEP 2 — CREATE SHOP\_MEMBERS TABLE

CREATE TABLE public.shop\_members (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; shop\_id uuid NOT NULL,

&#x20; user\_id uuid NOT NULL,

&#x20; email text,

&#x20; role text NOT NULL CHECK (role = ANY (ARRAY\['owner'::text, 'member'::text])),

&#x20; membership\_status text NOT NULL DEFAULT 'active'::text CHECK (membership\_status = ANY (ARRAY\['active'::text, 'inactive'::text, 'removed'::text])),

&#x20; added\_by uuid,

&#x20; joined\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; removed\_at timestamp with time zone,

&#x20; CONSTRAINT shop\_members\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT shop\_members\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id) ON DELETE CASCADE,

&#x20; CONSTRAINT shop\_members\_unique\_shop\_user UNIQUE(shop\_id, user\_id)

);



\-- STEP 3 — CREATE CUSTOMERS TABLE

CREATE TABLE public.customers (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; shop\_id uuid NOT NULL,

&#x20; first\_name text NOT NULL,

&#x20; last\_name text NOT NULL,

&#x20; reference text,

&#x20; status text NOT NULL DEFAULT 'active'::text CHECK (status = ANY (ARRAY\['active'::text, 'settled'::text, 'archived'::text])),

&#x20; merged\_into\_customer\_id uuid,

&#x20; settled\_at timestamp with time zone,

&#x20; archived\_at timestamp with time zone,

&#x20; created\_by uuid NOT NULL,

&#x20; updated\_by uuid,

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; updated\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT customers\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT customers\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id) ON DELETE CASCADE,

&#x20; CONSTRAINT customers\_merged\_into\_fkey FOREIGN KEY (merged\_into\_customer\_id) REFERENCES public.customers(id) ON DELETE SET NULL,

&#x20; CHECK (merged\_into\_customer\_id IS NULL OR merged\_into\_customer\_id != id)

);



\-- STEP 4 — CREATE TRANSACTIONS TABLE

CREATE TABLE public.transactions (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; shop\_id uuid NOT NULL,

&#x20; customer\_id uuid NOT NULL,

&#x20; type text NOT NULL CHECK (type = ANY (ARRAY\['debt'::text, 'payment'::text, 'void'::text])),

&#x20; amount numeric NOT NULL CHECK (amount > 0::numeric),

&#x20; note text,

&#x20; parent\_transaction\_id uuid,

&#x20; created\_by uuid NOT NULL,

&#x20; updated\_by uuid,

&#x20; version integer NOT NULL DEFAULT 1,

&#x20; is\_voided boolean NOT NULL DEFAULT false,

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; updated\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT transactions\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT transactions\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id) ON DELETE CASCADE,

&#x20; CONSTRAINT transactions\_customer\_id\_fkey FOREIGN KEY (customer\_id) REFERENCES public.customers(id) ON DELETE RESTRICT,

&#x20; CONSTRAINT transactions\_parent\_fk FOREIGN KEY (parent\_transaction\_id) REFERENCES public.transactions(id) ON DELETE RESTRICT,

&#x20; CHECK (type != 'void' OR parent\_transaction\_id IS NOT NULL)

);



\-- STEP 5 — CREATE AUDIT\_LOGS TABLE

CREATE TABLE public.audit\_logs (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; shop\_id uuid NOT NULL,

&#x20; actor\_user\_id uuid NOT NULL,

&#x20; action\_type text NOT NULL,

&#x20; entity\_type text NOT NULL,

&#x20; entity\_id uuid NOT NULL,

&#x20; metadata jsonb,

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT audit\_logs\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT audit\_logs\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id) ON DELETE CASCADE

);



\-- STEP 6 — CREATE SYNC\_OPERATIONS TABLE

CREATE TABLE public.sync\_operations (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; device\_id text NOT NULL,

&#x20; shop\_id uuid NOT NULL,

&#x20; entity\_type text NOT NULL,

&#x20; entity\_id uuid NOT NULL,

&#x20; operation\_type text NOT NULL,

&#x20; payload jsonb NOT NULL,

&#x20; operation\_status text NOT NULL DEFAULT 'pending'::text CHECK (operation\_status = ANY (ARRAY\['pending'::text, 'synced'::text, 'failed'::text, 'conflict'::text])),

&#x20; retry\_count integer NOT NULL DEFAULT 0,

&#x20; version integer NOT NULL DEFAULT 1,

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; synced\_at timestamp with time zone,

&#x20; CONSTRAINT sync\_operations\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT sync\_operations\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id) ON DELETE CASCADE

);



\-- STEP 7 — CREATE SHOP\_INVITES TABLE

CREATE TABLE public.shop\_invites (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; shop\_id uuid NOT NULL,

&#x20; invited\_email text NOT NULL,

&#x20; invited\_by uuid NOT NULL,

&#x20; status text NOT NULL DEFAULT 'pending'::text CHECK (status = ANY (ARRAY\['pending'::text, 'accepted'::text, 'expired'::text, 'cancelled'::text])),

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; accepted\_at timestamp with time zone,

&#x20; CONSTRAINT shop\_invites\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT shop\_invites\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id) ON DELETE CASCADE

);



\-- Create partial unique index for pending invites

CREATE UNIQUE INDEX idx\_shop\_invites\_pending\_unique ON public.shop\_invites(shop\_id, invited\_email) WHERE (status = 'pending'::text);



\-- STEP 8 — CREATE DEVICE\_SESSIONS TABLE

CREATE TABLE public.device\_sessions (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; user\_id uuid NOT NULL,

&#x20; device\_id text NOT NULL,

&#x20; shop\_id uuid NOT NULL,

&#x20; last\_seen\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT device\_sessions\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT device\_sessions\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id) ON DELETE CASCADE,

&#x20; CONSTRAINT device\_sessions\_unique UNIQUE(user\_id, device\_id, shop\_id)

);



\-- ============================================================================

\-- ENABLE ROW LEVEL SECURITY

\-- ============================================================================



ALTER TABLE public.shops ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.shop\_members ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.customers ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.transactions ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.audit\_logs ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.sync\_operations ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.shop\_invites ENABLE ROW LEVEL SECURITY;

ALTER TABLE public.device\_sessions ENABLE ROW LEVEL SECURITY;



\-- ============================================================================

\-- SHOPS POLICIES

\-- ============================================================================



CREATE POLICY "members can view shops" ON public.shops

FOR SELECT TO authenticated

USING (

&#x20; owner\_user\_id = auth.uid() OR

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shop\_members sm

&#x20;   WHERE sm.shop\_id = shops.id

&#x20;   AND sm.user\_id = auth.uid()

&#x20;   AND sm.membership\_status = 'active'

&#x20; )

);



CREATE POLICY "authenticated users can create shops" ON public.shops

FOR INSERT TO authenticated

WITH CHECK (auth.uid() = owner\_user\_id);



CREATE POLICY "owners can update shops" ON public.shops

FOR UPDATE TO authenticated

USING (owner\_user\_id = auth.uid());



CREATE POLICY "owners can delete shops" ON public.shops

FOR DELETE TO authenticated

USING (owner\_user\_id = auth.uid());



\-- ============================================================================

\-- SHOP\_MEMBERS POLICIES

\-- ============================================================================



CREATE POLICY "members can view shop members" ON public.shop\_members

FOR SELECT TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shop\_members sm

&#x20;   WHERE sm.shop\_id = shop\_members.shop\_id

&#x20;   AND sm.user\_id = auth.uid()

&#x20;   AND sm.membership\_status = 'active'

&#x20; )

);



CREATE POLICY "owners can add members" ON public.shop\_members

FOR INSERT TO authenticated

WITH CHECK (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shops s

&#x20;   WHERE s.id = shop\_members.shop\_id

&#x20;   AND s.owner\_user\_id = auth.uid()

&#x20; )

);



CREATE POLICY "owners can update members" ON public.shop\_members

FOR UPDATE TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shops s

&#x20;   WHERE s.id = shop\_members.shop\_id

&#x20;   AND s.owner\_user\_id = auth.uid()

&#x20; )

);



CREATE POLICY "owners can remove members" ON public.shop\_members

FOR DELETE TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shops s

&#x20;   WHERE s.id = shop\_members.shop\_id

&#x20;   AND s.owner\_user\_id = auth.uid()

&#x20; )

);



\-- ============================================================================

\-- CUSTOMERS POLICIES

\-- ============================================================================



CREATE POLICY "members can manage customers" ON public.customers

FOR ALL TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shop\_members sm

&#x20;   WHERE sm.shop\_id = customers.shop\_id

&#x20;   AND sm.user\_id = auth.uid()

&#x20;   AND sm.membership\_status = 'active'

&#x20; )

);



\-- ============================================================================

\-- TRANSACTIONS POLICIES

\-- ============================================================================



CREATE POLICY "members can manage transactions" ON public.transactions

FOR ALL TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shop\_members sm

&#x20;   WHERE sm.shop\_id = transactions.shop\_id

&#x20;   AND sm.user\_id = auth.uid()

&#x20;   AND sm.membership\_status = 'active'

&#x20; )

);



\-- ============================================================================

\-- AUDIT\_LOGS POLICIES

\-- ============================================================================



CREATE POLICY "members can view audit logs" ON public.audit\_logs

FOR SELECT TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shop\_members sm

&#x20;   WHERE sm.shop\_id = audit\_logs.shop\_id

&#x20;   AND sm.user\_id = auth.uid()

&#x20;   AND sm.membership\_status = 'active'

&#x20; )

);



CREATE POLICY "prevent direct audit inserts" ON public.audit\_logs

FOR INSERT TO authenticated

WITH CHECK (false);



\-- ============================================================================

\-- SYNC\_OPERATIONS POLICIES

\-- ============================================================================



CREATE POLICY "members can manage sync operations" ON public.sync\_operations

FOR ALL TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shop\_members sm

&#x20;   WHERE sm.shop\_id = sync\_operations.shop\_id

&#x20;   AND sm.user\_id = auth.uid()

&#x20;   AND sm.membership\_status = 'active'

&#x20; )

);



\-- ============================================================================

\-- SHOP\_INVITES POLICIES

\-- ============================================================================



CREATE POLICY "members can view invites" ON public.shop\_invites

FOR SELECT TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shop\_members sm

&#x20;   WHERE sm.shop\_id = shop\_invites.shop\_id

&#x20;   AND sm.user\_id = auth.uid()

&#x20;   AND sm.membership\_status = 'active'

&#x20; )

);



CREATE POLICY "owners can manage invites" ON public.shop\_invites

FOR ALL TO authenticated

USING (

&#x20; EXISTS (

&#x20;   SELECT 1 FROM public.shops s

&#x20;   WHERE s.id = shop\_invites.shop\_id

&#x20;   AND s.owner\_user\_id = auth.uid()

&#x20; )

);



\-- ============================================================================

\-- DEVICE\_SESSIONS POLICIES

\-- ============================================================================



CREATE POLICY "users manage own sessions" ON public.device\_sessions

FOR ALL TO authenticated

USING (user\_id = auth.uid());



\-- ============================================================================

\-- TRIGGERS

\-- ============================================================================



CREATE OR REPLACE FUNCTION public.update\_updated\_at\_column()

RETURNS TRIGGER AS $$

BEGIN

&#x20; NEW.updated\_at = now();

&#x20; RETURN NEW;

END;

$$ LANGUAGE plpgsql;



CREATE TRIGGER update\_shops\_updated\_at

BEFORE UPDATE ON public.shops

FOR EACH ROW

EXECUTE FUNCTION public.update\_updated\_at\_column();



CREATE TRIGGER update\_customers\_updated\_at

BEFORE UPDATE ON public.customers

FOR EACH ROW

EXECUTE FUNCTION public.update\_updated\_at\_column();



CREATE TRIGGER update\_transactions\_updated\_at

BEFORE UPDATE ON public.transactions

FOR EACH ROW

EXECUTE FUNCTION public.update\_updated\_at\_column();



\-- ============================================================================

\-- AUDIT TRIGGER

\-- ============================================================================



CREATE OR REPLACE FUNCTION public.audit\_log\_trigger()

RETURNS TRIGGER AS $$

BEGIN

&#x20; INSERT INTO public.audit\_logs (shop\_id, actor\_user\_id, action\_type, entity\_type, entity\_id, metadata)

&#x20; VALUES(

&#x20;   COALESCE(NEW.shop\_id, OLD.shop\_id),

&#x20;   auth.uid(),

&#x20;   CASE WHEN TG\_OP = 'INSERT' THEN 'CREATE'

&#x20;        WHEN TG\_OP = 'UPDATE' THEN 'UPDATE'

&#x20;        WHEN TG\_OP = 'DELETE' THEN 'DELETE' END,

&#x20;   TG\_TABLE\_NAME,

&#x20;   COALESCE(NEW.id, OLD.id),

&#x20;   CASE WHEN TG\_OP = 'DELETE' THEN jsonb\_build\_object('deleted', to\_jsonb(OLD))

&#x20;        ELSE jsonb\_build\_object('data', to\_jsonb(NEW)) END

&#x20; );

&#x20; RETURN CASE WHEN TG\_OP = 'DELETE' THEN OLD ELSE NEW END;

END;

$$ LANGUAGE plpgsql;



CREATE TRIGGER audit\_customers AFTER INSERT OR UPDATE OR DELETE ON public.customers FOR EACH ROW EXECUTE FUNCTION public.audit\_log\_trigger();

CREATE TRIGGER audit\_transactions AFTER INSERT OR UPDATE OR DELETE ON public.transactions FOR EACH ROW EXECUTE FUNCTION public.audit\_log\_trigger();

CREATE TRIGGER audit\_shop\_members AFTER INSERT OR UPDATE OR DELETE ON public.shop\_members FOR EACH ROW EXECUTE FUNCTION public.audit\_log\_trigger();

CREATE TRIGGER audit\_shops AFTER INSERT OR UPDATE OR DELETE ON public.shops FOR EACH ROW EXECUTE FUNCTION public.audit\_log\_trigger();

