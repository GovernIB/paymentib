package es.caib.paymentib.rest.api.v1;

/**
 * Datos adicionales que se pueden verificar aparte del localizador.
 *
 * @author Indra
 *
 */
public class RDatosVerificarPago {

	/** Sujeto pasivo nif. */
	private String sujetoPasivoNif;

	/** Sujeto pasivo nombre. */
	private String sujetoPasivoNombre;

	/** Modelo pago. */
	private String modelo;

	/** Concepto pago. */
	private String concepto;

	/** Código tasa (opcional según pasarela pago). */
	private String tasaId;

	/** Importe (en cents). */
	private int importe;

	/** Multiplicador (cuando el pago implique multiplicar n veces el importe). */
	private int multiplicador = 1;

	/**
	 * Obtiene el NIF del sujeto pasivo.
	 *
	 * @return NIF del sujeto pasivo
	 */
	public String getSujetoPasivoNif() {
		return sujetoPasivoNif;
	}

	/**
	 * Establece el NIF del sujeto pasivo.
	 *
	 * @param sujetoPasivoNif NIF del sujeto pasivo
	 */
	public void setSujetoPasivoNif(String sujetoPasivoNif) {
		this.sujetoPasivoNif = sujetoPasivoNif;
	}

	/**
	 * Obtiene el nombre del sujeto pasivo.
	 *
	 * @return nombre del sujeto pasivo
	 */
	public String getSujetoPasivoNombre() {
		return sujetoPasivoNombre;
	}

	/**
	 * Establece el nombre del sujeto pasivo.
	 *
	 * @param sujetoPasivoNombre nombre del sujeto pasivo
	 */
	public void setSujetoPasivoNombre(String sujetoPasivoNombre) {
		this.sujetoPasivoNombre = sujetoPasivoNombre;
	}

	/**
	 * Obtiene el modelo de pago.
	 *
	 * @return modelo de pago
	 */
	public String getModelo() {
		return modelo;
	}

	/**
	 * Establece el modelo de pago.
	 *
	 * @param modelo modelo de pago
	 */
	public void setModelo(String modelo) {
		this.modelo = modelo;
	}

	/**
	 * Obtiene el concepto de pago.
	 *
	 * @return concepto de pago
	 */
	public String getConcepto() {
		return concepto;
	}

	/**
	 * Establece el concepto de pago.
	 *
	 * @param concepto concepto de pago
	 */
	public void setConcepto(String concepto) {
		this.concepto = concepto;
	}

	/**
	 * Obtiene el identificador de la tasa.
	 *
	 * @return identificador de la tasa
	 */
	public String getTasaId() {
		return tasaId;
	}

	/**
	 * Establece el identificador de la tasa.
	 *
	 * @param tasaId identificador de la tasa
	 */
	public void setTasaId(String tasaId) {
		this.tasaId = tasaId;
	}

	/**
	 * Obtiene el importe en céntimos.
	 *
	 * @return importe en céntimos
	 */
	public int getImporte() {
		return importe;
	}

	/**
	 * Establece el importe en céntimos.
	 *
	 * @param importe importe en céntimos
	 */
	public void setImporte(int importe) {
		this.importe = importe;
	}

	/**
	 * Obtiene el multiplicador del importe.
	 *
	 * @return multiplicador del importe
	 */
	public int getMultiplicador() {
		return multiplicador;
	}

	/**
	 * Establece el multiplicador del importe.
	 *
	 * @param multiplicador multiplicador del importe
	 */
	public void setMultiplicador(int multiplicador) {
		this.multiplicador = multiplicador;
	}

	/**
	 * Devuelve una representación en cadena de los datos de verificación del pago.
	 *
	 * @return representación en cadena de los datos de verificación del pago
	 */
	public String toString() {
		return "DatosVerificarPago [sujetoPasivoNif=" + sujetoPasivoNif + ", sujetoPasivoNombre=" + sujetoPasivoNombre
				+ ", modelo=" + modelo + ", concepto=" + concepto + ", tasaId=" + tasaId + ", importe=" + importe
				+ ", multiplicador=" + multiplicador + "]";
	}

}
