CREATE OR REPLACE FUNCTION prevent_delete()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Cannot delete from this table';
RETURN OLD;
END;
$$;

CREATE TRIGGER trigger_prevent_delete_categories
    BEFORE DELETE ON categories
    FOR EACH ROW
    EXECUTE FUNCTION prevent_delete();

CREATE TRIGGER trigger_prevent_delete_suppliers
    BEFORE DELETE ON suppliers
    FOR EACH ROW
    EXECUTE FUNCTION prevent_delete();

CREATE TRIGGER trigger_prevent_delete_products
    BEFORE DELETE ON products
    FOR EACH ROW
    EXECUTE FUNCTION prevent_delete();

CREATE TRIGGER trigger_prevent_delete_product_supplier
    BEFORE DELETE ON product_supplier
    FOR EACH ROW
    EXECUTE FUNCTION prevent_delete();

CREATE TRIGGER trigger_prevent_delete_stock_movements
    BEFORE DELETE ON stock_movements
    FOR EACH ROW
    EXECUTE FUNCTION prevent_delete();

CREATE TRIGGER trigger_prevent_delete_inventory
    BEFORE DELETE ON inventory
    FOR EACH ROW
    EXECUTE FUNCTION prevent_delete();

CREATE OR REPLACE FUNCTION prevent_product_supplier_update()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.active = FALSE THEN
        RAISE EXCEPTION 'Closed association cannot be modified';
END IF;

    IF OLD.active = TRUE AND NEW.active = TRUE THEN
        RAISE EXCEPTION 'Cannot modify an active association';
END IF;

    IF OLD.active = TRUE
        AND NEW.active = FALSE
        AND NEW.valid_until IS NULL
    THEN
        RAISE EXCEPTION 'Cannot close association without valid_until value';
END IF;

    IF OLD.id <> NEW.id
        OR OLD.product_id <> NEW.product_id
        OR OLD.supplier_id <> NEW.supplier_id
        OR OLD.purchase_price <> NEW.purchase_price
        OR OLD.valid_from <> NEW.valid_from
    THEN
        RAISE EXCEPTION 'Immutable fields cannot be modified';
END IF;

    IF OLD.active = TRUE
        AND NEW.active = FALSE
        AND NEW.valid_until IS NOT NULL
    THEN
        RETURN NEW;
END IF;

    RAISE EXCEPTION 'Invalid product-supplier association update';
END;
$$;

CREATE TRIGGER trigger_prevent_uncontrolled_update_product_supplier
    BEFORE UPDATE ON product_supplier
    FOR EACH ROW
    EXECUTE FUNCTION prevent_product_supplier_update();

CREATE OR REPLACE FUNCTION prevent_stock_movement_update()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Cannot modify stock_movements';
END;
$$;

CREATE TRIGGER trigger_prevent_update_stock_movements
    BEFORE UPDATE ON stock_movements
    FOR EACH ROW
    EXECUTE FUNCTION prevent_stock_movement_update();

CREATE OR REPLACE FUNCTION stock_movements_correction_of_id_only_adjustment()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.correction_of_id IS NOT NULL
        AND NEW.type <> 'ADJUSTMENT'
    THEN
        RAISE EXCEPTION 'Correction actions are only adjustment type';
END IF;

RETURN NEW;
END;
$$;

CREATE TRIGGER trigger_validate_stock_movement_correction
    BEFORE INSERT ON stock_movements
    FOR EACH ROW
    EXECUTE FUNCTION stock_movements_correction_of_id_only_adjustment();

CREATE OR REPLACE FUNCTION prevent_inventory_uncontrolled_update()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.id <> NEW.id OR OLD.product_id <> NEW.product_id THEN
        RAISE EXCEPTION 'Immutable fields cannot be modified';
END IF;

RETURN NEW;
END;
$$;

CREATE TRIGGER trigger_prevent_uncontrolled_inventory_update
    BEFORE UPDATE ON inventory
    FOR EACH ROW
    EXECUTE FUNCTION prevent_inventory_uncontrolled_update();

CREATE OR REPLACE FUNCTION update_inventory_timestamp()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = clock_timestamp();

RETURN NEW;
END;
$$;

CREATE TRIGGER trigger_update_inventory_timestamp
    BEFORE UPDATE ON inventory
    FOR EACH ROW
    EXECUTE FUNCTION update_inventory_timestamp();

CREATE OR REPLACE FUNCTION prevent_uncontrolled_products_update()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.sku <> NEW.sku THEN
        RAISE EXCEPTION 'Immutable fields cannot be modified';
END IF;

RETURN NEW;
END;
$$;

CREATE TRIGGER trigger_prevent_uncontrolled_products_update
    BEFORE UPDATE ON products
    FOR EACH ROW
    EXECUTE FUNCTION prevent_uncontrolled_products_update();

CREATE OR REPLACE FUNCTION prevent_uncontrolled_idempotency_records_delete()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF OLD.status = 'IN_PROGRESS' THEN
        RAISE EXCEPTION 'Cannot delete a record IN_PROGRESS';
END IF;

    IF clock_timestamp() < OLD.expires_at THEN
        RAISE EXCEPTION 'Cannot delete unexpired keys';
END IF;

RETURN OLD;
END;
$$;

CREATE TRIGGER trigger_prevent_uncontrolled_idempotency_records_delete
    BEFORE DELETE ON idempotency_records
    FOR EACH ROW
    EXECUTE FUNCTION prevent_uncontrolled_idempotency_records_delete();