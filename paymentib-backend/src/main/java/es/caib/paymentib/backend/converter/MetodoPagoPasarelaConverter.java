package es.caib.paymentib.backend.converter;

import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.ConverterException;
import javax.faces.convert.FacesConverter;

import es.caib.paymentib.core.api.model.pago.MetodoPagoPasarela;

@FacesConverter("metodoPagoPasarelaConverter")
public class MetodoPagoPasarelaConverter implements Converter {

	private static final String SEPARADOR = "|";
	private static final String VALOR_NO_INFORMADO = "noInformado";

	@Override
	public Object getAsObject(final FacesContext context, final UIComponent component, final String value) {
		if (value == null || value.isEmpty()) {
			return null;
		}
		if (VALOR_NO_INFORMADO.equals(value)) {
			return MetodoPagoPasarela.noInformado();
		}

		final int separador = value.indexOf(SEPARADOR);
		if (separador <= 0 || separador != value.lastIndexOf(SEPARADOR) || separador == value.length() - 1) {
			throw new ConverterException(new IllegalArgumentException("Valor del selector de método de pago no válido"));
		}
		try {
			return new MetodoPagoPasarela(value.substring(0, separador), value.substring(separador + 1));
		} catch (final IllegalArgumentException e) {
			throw new ConverterException(e);
		}
	}

	@Override
	public String getAsString(final FacesContext context, final UIComponent component, final Object value) {
		if (value == null) {
			return "";
		}
		if (!(value instanceof MetodoPagoPasarela)) {
			throw new ConverterException(new IllegalArgumentException("El valor debe ser un método de pago con pasarela"));
		}
		final MetodoPagoPasarela metodoPagoPasarela = (MetodoPagoPasarela) value;
		if (metodoPagoPasarela.isNoInformado()) {
			return VALOR_NO_INFORMADO;
		}
		final String pasarelaId = metodoPagoPasarela.getPasarelaId();
		final String metodoPagoId = metodoPagoPasarela.getMetodoPagoId();
		if (pasarelaId.contains(SEPARADOR) || metodoPagoId.contains(SEPARADOR)) {
			throw new ConverterException(new IllegalArgumentException("Los identificadores no pueden contener el separador del selector"));
		}
		return pasarelaId + SEPARADOR + metodoPagoId;
	}
}
