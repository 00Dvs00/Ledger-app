\-- WARNING: This schema is for context only and is not meant to be run.

\-- Table order and constraints may not be valid for execution.



CREATE TABLE public.shops (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; name text NOT NULL,

&#x20; owner\_user\_id uuid NOT NULL,

&#x20; status text NOT NULL DEFAULT 'active'::text CHECK (status = ANY (ARRAY\['active'::text, 'inactive'::text])),

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; updated\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT shops\_pkey PRIMARY KEY (id)

);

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

&#x20; display\_name text,

&#x20; CONSTRAINT shop\_members\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT shop\_members\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id)

);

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

&#x20; CONSTRAINT customers\_merged\_into\_fkey FOREIGN KEY (merged\_into\_customer\_id) REFERENCES public.customers(id),

&#x20; CONSTRAINT customers\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id)

);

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

&#x20; CONSTRAINT transactions\_customer\_id\_fkey FOREIGN KEY (customer\_id) REFERENCES public.customers(id),

&#x20; CONSTRAINT transactions\_parent\_fk FOREIGN KEY (parent\_transaction\_id) REFERENCES public.transactions(id),

&#x20; CONSTRAINT transactions\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id)

);

CREATE TABLE public.audit\_logs (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; shop\_id uuid NOT NULL,

&#x20; actor\_user\_id uuid,

&#x20; action\_type text NOT NULL,

&#x20; entity\_type text NOT NULL,

&#x20; entity\_id uuid NOT NULL,

&#x20; metadata jsonb,

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT audit\_logs\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT audit\_logs\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id)

);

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

&#x20; CONSTRAINT sync\_operations\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id)

);

CREATE TABLE public.shop\_invites (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; shop\_id uuid NOT NULL,

&#x20; invited\_email text NOT NULL,

&#x20; invited\_by uuid NOT NULL,

&#x20; status text NOT NULL DEFAULT 'pending'::text CHECK (status = ANY (ARRAY\['pending'::text, 'accepted'::text, 'expired'::text, 'cancelled'::text])),

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; accepted\_at timestamp with time zone,

&#x20; CONSTRAINT shop\_invites\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT shop\_invites\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id)

);

CREATE TABLE public.device\_sessions (

&#x20; id uuid NOT NULL DEFAULT gen\_random\_uuid(),

&#x20; user\_id uuid NOT NULL,

&#x20; device\_id text NOT NULL,

&#x20; shop\_id uuid NOT NULL,

&#x20; last\_seen\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; created\_at timestamp with time zone NOT NULL DEFAULT now(),

&#x20; CONSTRAINT device\_sessions\_pkey PRIMARY KEY (id),

&#x20; CONSTRAINT device\_sessions\_shop\_id\_fkey FOREIGN KEY (shop\_id) REFERENCES public.shops(id)

);

RLS POLICIES:
\[

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "audit\_logs",

&#x20;   "policy\_name": "members can view audit logs",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"members can view audit logs\\" ON public.audit\_logs AS PERMISSIVE FOR SELECT TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shop\_members sm\\n  WHERE ((sm.shop\_id = audit\_logs.shop\_id) AND (sm.user\_id = auth.uid()) AND (sm.membership\_status = 'active'::text)))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "audit\_logs",

&#x20;   "policy\_name": "prevent direct audit inserts",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"prevent direct audit inserts\\" ON public.audit\_logs AS PERMISSIVE FOR INSERT TO authenticated WITH CHECK (false);"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "customers",

&#x20;   "policy\_name": "members can manage customers",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"members can manage customers\\" ON public.customers AS PERMISSIVE FOR ALL TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shop\_members sm\\n  WHERE ((sm.shop\_id = customers.shop\_id) AND (sm.user\_id = auth.uid()) AND (sm.membership\_status = 'active'::text)))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "device\_sessions",

&#x20;   "policy\_name": "users manage own sessions",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"users manage own sessions\\" ON public.device\_sessions AS PERMISSIVE FOR ALL TO authenticated USING ((user\_id = auth.uid()));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shop\_invites",

&#x20;   "policy\_name": "members can view invites",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"members can view invites\\" ON public.shop\_invites AS PERMISSIVE FOR SELECT TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shop\_members sm\\n  WHERE ((sm.shop\_id = shop\_invites.shop\_id) AND (sm.user\_id = auth.uid()) AND (sm.membership\_status = 'active'::text)))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shop\_invites",

&#x20;   "policy\_name": "owners can manage invites",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"owners can manage invites\\" ON public.shop\_invites AS PERMISSIVE FOR ALL TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shops s\\n  WHERE ((s.id = shop\_invites.shop\_id) AND (s.owner\_user\_id = auth.uid())))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shop\_members",

&#x20;   "policy\_name": "allow\_self\_join",

&#x20;   "complete\_sql\_definition": "CREATE POLICY allow\_self\_join ON public.shop\_members AS PERMISSIVE FOR INSERT TO authenticated WITH CHECK (((auth.uid() = user\_id) AND (role = 'member'::text) AND (membership\_status = 'active'::text)));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shop\_members",

&#x20;   "policy\_name": "members\_select\_policy",

&#x20;   "complete\_sql\_definition": "CREATE POLICY members\_select\_policy ON public.shop\_members AS PERMISSIVE FOR SELECT TO authenticated USING (((user\_id = auth.uid()) OR check\_is\_shop\_owner(shop\_id, auth.uid())));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shop\_members",

&#x20;   "policy\_name": "owners can add members",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"owners can add members\\" ON public.shop\_members AS PERMISSIVE FOR INSERT TO authenticated WITH CHECK ((EXISTS ( SELECT 1\\n   FROM shops s\\n  WHERE ((s.id = shop\_members.shop\_id) AND (s.owner\_user\_id = auth.uid())))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shop\_members",

&#x20;   "policy\_name": "owners can remove members",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"owners can remove members\\" ON public.shop\_members AS PERMISSIVE FOR DELETE TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shops s\\n  WHERE ((s.id = shop\_members.shop\_id) AND (s.owner\_user\_id = auth.uid())))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shop\_members",

&#x20;   "policy\_name": "owners can update members",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"owners can update members\\" ON public.shop\_members AS PERMISSIVE FOR UPDATE TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shops s\\n  WHERE ((s.id = shop\_members.shop\_id) AND (s.owner\_user\_id = auth.uid())))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shops",

&#x20;   "policy\_name": "Owners can delete their own shops",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"Owners can delete their own shops\\" ON public.shops AS PERMISSIVE FOR DELETE TO authenticated USING ((auth.uid() = owner\_user\_id));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shops",

&#x20;   "policy\_name": "authenticated users can create shops",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"authenticated users can create shops\\" ON public.shops AS PERMISSIVE FOR INSERT TO authenticated WITH CHECK ((auth.uid() = owner\_user\_id));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shops",

&#x20;   "policy\_name": "owners can delete shops",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"owners can delete shops\\" ON public.shops AS PERMISSIVE FOR DELETE TO authenticated USING ((owner\_user\_id = auth.uid()));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shops",

&#x20;   "policy\_name": "owners can update shops",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"owners can update shops\\" ON public.shops AS PERMISSIVE FOR UPDATE TO authenticated USING ((owner\_user\_id = auth.uid()));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "shops",

&#x20;   "policy\_name": "shops\_select\_policy",

&#x20;   "complete\_sql\_definition": "CREATE POLICY shops\_select\_policy ON public.shops AS PERMISSIVE FOR SELECT TO authenticated USING (((owner\_user\_id = auth.uid()) OR check\_is\_shop\_member(id, auth.uid())));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "sync\_operations",

&#x20;   "policy\_name": "members can manage sync operations",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"members can manage sync operations\\" ON public.sync\_operations AS PERMISSIVE FOR ALL TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shop\_members sm\\n  WHERE ((sm.shop\_id = sync\_operations.shop\_id) AND (sm.user\_id = auth.uid()) AND (sm.membership\_status = 'active'::text)))));"

&#x20; },

&#x20; {

&#x20;   "schema\_name": "public",

&#x20;   "table\_name": "transactions",

&#x20;   "policy\_name": "members can manage transactions",

&#x20;   "complete\_sql\_definition": "CREATE POLICY \\"members can manage transactions\\" ON public.transactions AS PERMISSIVE FOR ALL TO authenticated USING ((EXISTS ( SELECT 1\\n   FROM shop\_members sm\\n  WHERE ((sm.shop\_id = transactions.shop\_id) AND (sm.user\_id = auth.uid()) AND (sm.membership\_status = 'active'::text)))));"

&#x20; }

]

