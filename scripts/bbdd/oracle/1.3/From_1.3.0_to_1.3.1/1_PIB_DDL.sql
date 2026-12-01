ALTER TABLE PIB_PAGOE ADD PAE_MULTI NUMBER(3) DEFAULT 1 NOT NULL;
comment on column  PIB_PAGOE.PAE_MULTI is 'Multiplicador de pago (cuando el pago = importe x multiplicador)';
