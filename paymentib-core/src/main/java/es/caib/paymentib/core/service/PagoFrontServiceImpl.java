package es.caib.paymentib.core.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import es.caib.paymentib.plugins.api.TypeValidacionPagoExterno;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import es.caib.paymentib.core.api.exception.CartaPagoException;
import es.caib.paymentib.core.api.exception.ConsultarTasaException;
import es.caib.paymentib.core.api.exception.EstadoSesionPagoException;
import es.caib.paymentib.core.api.exception.InicioPagoException;
import es.caib.paymentib.core.api.exception.JustificantePagoException;
import es.caib.paymentib.core.api.exception.NoExisteSesionPagoException;
import es.caib.paymentib.core.api.exception.ObtenerEntidadesException;
import es.caib.paymentib.core.api.exception.TokenSesionPagoException;
import es.caib.paymentib.core.api.model.pago.DatosSesionPago;
import es.caib.paymentib.core.api.model.pago.DatosVerificarPago;
import es.caib.paymentib.core.api.model.pago.FiltroPago;
import es.caib.paymentib.core.api.service.PagoFrontService;
import es.caib.paymentib.core.api.util.GeneradorId;
import es.caib.paymentib.core.service.component.ConfiguracionComponent;
import es.caib.paymentib.core.service.repository.dao.PagoDao;
import es.caib.paymentib.core.service.util.GeneradorJustificantePago;
import es.caib.paymentib.plugins.api.DatosPago;
import es.caib.paymentib.plugins.api.EntidadPago;
import es.caib.paymentib.plugins.api.EstadoPago;
import es.caib.paymentib.plugins.api.IPasarelaPagoPlugin;
import es.caib.paymentib.plugins.api.PasarelaPagoException;
import es.caib.paymentib.plugins.api.TypeEstadoPago;
import es.caib.paymentib.plugins.api.UrlRedireccionPasarelaPago;

/**
 * Implementación PagoFrontService.
 *
 * @author Indra
 */
@Service
@Transactional
public final class PagoFrontServiceImpl implements PagoFrontService {

	/** Log. */
	private final org.slf4j.Logger log = LoggerFactory.getLogger(PagoFrontServiceImpl.class);

	/** Configuracion. */
	@Autowired
	private ConfiguracionComponent config;

	/** Dao. */
	@Autowired
	private PagoDao dao;

	@Override
	public DatosSesionPago crearPagoElectronico(final String pasarelaId, final DatosPago datosPago,
			final String urlCallbackAppOrigen) {

		// Almacenar en persistencia los datos del pago y retorna token acceso
		final String tokenAcceso = GeneradorId.generarId();
		final String identificador = dao.create(pasarelaId, datosPago, urlCallbackAppOrigen, tokenAcceso);
		log.debug("Creado pago electronico con identificador: " + identificador + " y token acceso: " + tokenAcceso);

		return this.recuperarSesionPagoByIdentificador(identificador);
	}

	@Override
	public DatosSesionPago recuperarPagoElectronicoByToken(final String tokenSesion) {
		log.debug("Recuperando pago con token: " + tokenSesion);
		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByToken(tokenSesion);
		log.debug("Recuperado pago  " + dp.getDatosPago().getIdentificador());
		// Retornamos datos sesión pago
		return dp;
	}

	@Override
	public DatosSesionPago recuperarPagoElectronico(final String identificador) {
		log.debug("Recuperando pago con identificador: " + identificador);
		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		log.debug("Recuperado pago  " + dp.getDatosPago().getIdentificador());
		// Retornamos datos sesión pago
		return dp;
	}

	@Override
	public void iniciarRedireccionPasarelaPago(final String identificador) {
		if (!dao.iniciarRedireccionPasarelaPago(identificador)) {
			throw new EstadoSesionPagoException(identificador, "La sesión de pago ya se ha iniciado para redirección a pasarela");
		}
	}

	@Override
	public UrlRedireccionPasarelaPago redirigirPasarelaPago(final String identificador, final String entidadPagoId,
			final String urlCallbackCompPagos) {

		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		if (dp.getEstado() != TypeEstadoPago.NO_INICIADO) {
			throw new EstadoSesionPagoException(identificador, "El estado debe ser no iniciado");
		}

		// Genera token y anexa a url callback
		final String token = GeneradorId.generarId();
		final String urlCallbackToken = urlCallbackCompPagos + "/" + token + ".html";

		// Crea plugin pago
		final IPasarelaPagoPlugin plgPago = crearPlugin(dp.getPasarelaId());

		// Genera pago en pasarela
		UrlRedireccionPasarelaPago url = null;
		try {
			url = plgPago.iniciarPagoElectronico(dp.getDatosPago(), entidadPagoId, urlCallbackToken);
		} catch (final PasarelaPagoException e) {
			throw new InicioPagoException(identificador, e);
		}

		// Almacena pago en persistencia cambiando estado
		dao.iniciar(dp.getDatosPago().getIdentificador(), url.getLocalizador(), token, entidadPagoId);

		log.debug("Redirigiendo a pasarela para pago con identificador: " + identificador + " y localizador: " + url.getLocalizador());
		return url;

	}

	@Override
	public List<EntidadPago> obtenerEntidadesPagoElectronico(final String identificador) {

		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		if (dp == null) {
			throw new NoExisteSesionPagoException(identificador);
		}

		// Crea plugin pago
		final IPasarelaPagoPlugin plgPago = crearPlugin(dp.getPasarelaId());

		// Obtiene entidades de pago
		try {
			return plgPago.obtenerEntidadesPagoElectronico(dp.getDatosPago().getIdioma(), dp.getDatosPago().getMetodosPago());
		} catch (final PasarelaPagoException e) {
			throw new ObtenerEntidadesException(e);
		}
	}

	@Override
	public EstadoPago verificarRetornoPagoElectronico(final String identificador,
			final Map<String, String[]> parametrosRetorno) {
		final EstadoPago res = verificarPagoImpl(identificador, true, parametrosRetorno, null);
		return res;
	}

	@Override
	public EstadoPago verificarPagoElectronico(final String identificador) {
		return verificarPagoElectronico(identificador, null);
	}

	@Override
	public EstadoPago verificarPagoElectronico(final String identificador, final DatosVerificarPago datosVerificarPago) {
		return verificarPagoImpl(identificador, false, null, datosVerificarPago);
	}

	@Override
	public byte[] obtenerJustificantePagoElectronico(final String identificador) {
		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		if (dp == null) {
			throw new NoExisteSesionPagoException(identificador);
		}

		// Verificamos estado pagado
		if (dp.getEstado() != TypeEstadoPago.PAGADO) {
			throw new EstadoSesionPagoException(identificador, "El pago no está completado");
		}

		// Crea plugin pago
		final IPasarelaPagoPlugin plgPago = crearPlugin(dp.getPasarelaId());

		// Obtiene justificante
		byte[] justif = null;
		try {
			justif = plgPago.obtenerJustificantePagoElectronico(dp.getDatosPago(), dp.getLocalizador(), dp.getFechaPago());

			// Si la pasarela no provee justificante, proveemos justificante genérico
			if (justif == null) {
				justif = GeneradorJustificantePago.generarJustificantePago(identificador, config.obtenerDirectorioConfiguracion(), dp);
			}

		} catch (final PasarelaPagoException e) {
			throw new JustificantePagoException(identificador, e);
		}

		return justif;

	}

	@Override
	public int consultaTasa(final String pasarelaId, final String idTasa) {
		// Crea plugin pago
		final IPasarelaPagoPlugin plgPago = crearPlugin(pasarelaId);
		// Consulta tasa
		try {
			return plgPago.consultaTasa(idTasa);
		} catch (final PasarelaPagoException e) {
			throw new ConsultarTasaException(idTasa, e);
		}
	}

	@Override
	public boolean permitePagoPresencial(final String pasarelaId) {
		// Crea plugin pago
		final IPasarelaPagoPlugin plgPago = crearPlugin(pasarelaId);
		// Consulta si permite paso presencial
		return plgPago.permitePagoPresencial();
	}

	@Override
	public byte[] obtenerCartaPagoPresencial(final String pasarelaId, final DatosPago datosPago) {
		// Crea plugin pago
		final IPasarelaPagoPlugin plgPago = crearPlugin(pasarelaId);
		// Consulta tasa
		try {
			return plgPago.obtenerCartaPagoPresencial(datosPago);
		} catch (final PasarelaPagoException e) {
			throw new CartaPagoException(e);
		}
	}

	@Override
	public String obtenerUrlFrontal() {
		return config.obtenerPropiedadConfiguracion("frontal.url");
	}

	@Override
	public List<DatosSesionPago> obtenerPagos(FiltroPago filtro, Date fechaDesde, Date fechaHasta, Long numPag,
											  Long maxNumElem) {
		return dao.getAllByFiltro(filtro, fechaDesde, fechaHasta, numPag, maxNumElem);
	}

	@Override
	public void establecerMensajeErrorNoControlado(String identificador, String mensajeError) {
		dao.actualizarMensajeError(identificador, mensajeError);
	}

	@Override
	public void seleccionarPagoExterno(String identificador) {
		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		if (dp.getEstado() != TypeEstadoPago.NO_INICIADO) {
			throw new EstadoSesionPagoException(identificador, "El estado debe ser no iniciado");
		}
		// Marcamos pago externo como metodo de pago seleccionado
		dao.seleccionarPagoExterno(identificador);
	}

	@Override
	public void cancelarPagoExterno(String identificador) {
		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		// Verificamos que pago no se ha iniciado
		if (dp.getEstado() != TypeEstadoPago.NO_INICIADO) {
			throw new EstadoSesionPagoException(identificador, "El estado debe ser no iniciado");
		}
		// Verificamos que pago externo es el metodo de pago seleccionado
		if (!StringUtils.equals(dp.getMetodoPagoSeleccionado(), IPasarelaPagoPlugin.ENTIDAD_PAGO_EXTERNO)) {
			throw new EstadoSesionPagoException(identificador, "No se puede cancelar pago externo porque el metodo de pago es " + dp.getMetodoPagoSeleccionado());
		}
		// Cancelamos pago externo
		dao.cancelarPagoExterno(identificador);
	}

	@Override
	public TypeValidacionPagoExterno verificarPagoExterno(String identificador, String localizador, Date fecha) {
		// Resultado
		TypeValidacionPagoExterno resultado;
		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		// Debe estar en estado no iniciado ya que no se ha iniciado pago contra pasarela
		if (dp.getEstado() != TypeEstadoPago.NO_INICIADO){
			throw new EstadoSesionPagoException(identificador, "El estado debe ser no iniciado para verificar pago externo");
		}
		// Validamos que no hay un pago registrado con ese localizador
		if (dao.getByLocalizador(localizador) != null) {
			resultado = TypeValidacionPagoExterno.LOCALIZADOR_DUPLICADO;
		} else {
			try {
				// Realizamos verificación con la pasarela
				final IPasarelaPagoPlugin plgPago = crearPlugin(dp.getPasarelaId());
				resultado = plgPago.verificarPagoExterno(dp.getDatosPago(), localizador, fecha);
				// Actualizamos resultado
				if (resultado == TypeValidacionPagoExterno.VERIFICADO) {
					// Actualizamos estado a pagado
					dao.verificadoPagoExterno(identificador, localizador, fecha);
				}
			} catch (PasarelaPagoException e) {
				resultado = TypeValidacionPagoExterno.NO_VERIFICADO;
				log.debug("Error al verificar pago externo para identificador " + identificador + ": " + e.getMessage());
			}
		}
		// Retornamos resultado
		return resultado;
	}

	// --------------------------------------------------------
	// Funciones privadas
	// --------------------------------------------------------

	/**
	 * Crea plugin pasarela pago.
	 *
	 * @param pasarelaId id pasarela
	 * @return plugin pago
	 */
	private IPasarelaPagoPlugin crearPlugin(final String pasarelaId) {
		final IPasarelaPagoPlugin plgPago = config.obtenerPluginPasarelaPago(pasarelaId);
		return plgPago;
	}

	private DatosSesionPago recuperarSesionPagoByToken(final String tokenSesion) {
		final DatosSesionPago dp = dao.getByToken(tokenSesion);
		if (dp == null) {
			throw new TokenSesionPagoException(tokenSesion);
		}
		return dp;
	}

	private DatosSesionPago recuperarSesionPagoByIdentificador(final String identificador) {
		final DatosSesionPago dp = dao.getByIdentificador(identificador);
		if (dp == null) {
			throw new NoExisteSesionPagoException(identificador);
		}
		return dp;
	}

	private EstadoPago verificarPagoImpl(final String identificador, final boolean retornoPago,
			final Map<String, String[]> parametrosRetorno, final DatosVerificarPago datosVerificarPago) {
		EstadoPago res = null;
		// Recuperamos sesion pago
		final DatosSesionPago dp = recuperarSesionPagoByIdentificador(identificador);
		// Si se han pasado datos de verificación, comprobamos que coinciden con los almacenados
		final boolean datosCorrectos = coincidenDatosPago(dp.getDatosPago(), datosVerificarPago);
		// Verificamos contra pasarela
		if (dp.getEstado() != TypeEstadoPago.NO_INICIADO && dp.getEstado() != TypeEstadoPago.PAGADO) {
			// Verificamos estado contra la pasarela
			final IPasarelaPagoPlugin plgPago = crearPlugin(dp.getPasarelaId());
			try {
				// Verifica estado pago según si es retorno o una verificación normal
				EstadoPago ep = null;
				if (retornoPago) {
					ep = plgPago.verificarRetornoPagoElectronico(dp.getDatosPago(), dp.getLocalizador(), dp.getMetodoPagoSeleccionado(),
							parametrosRetorno);
				} else {
					ep = plgPago.verificarPagoElectronico(dp.getDatosPago(), dp.getLocalizador(), dp.getMetodoPagoSeleccionado());
				}
				// Actualizamos estado
				dao.actualizarEstado(identificador, ep.getEstado(), ep.getFechaPago(), ep.getCodigoErrorPasarela(),
						ep.getMensajeErrorPasarela());
				res = ep;
			} catch (final PasarelaPagoException e) {
				// Si hay error, actualizamos mensaje error sin cambiar el estado
				String msgError = "No se ha podido verificar pago contra pasarela: " + e.getMessage() + "(" + ExceptionUtils.getRootCauseMessage(e) + ")";
				dao.actualizarMensajeError(identificador, msgError);
			}
		}

		// Si no se ha podido verificar, recuperamos estado de la base de datos
		if (res == null) {
			res = new EstadoPago();
			res.setEstado(dp.getEstado());
			res.setLocalizador(dp.getLocalizador());
			res.setMetodoPago(dp.getMetodoPagoSeleccionado());
			res.setFechaPago(dp.getFechaPago());
			res.setCodigoErrorPasarela(dp.getCodigoErrorPasarela());
			res.setMensajeErrorPasarela(dp.getMensajeErrorPasarela());
		}

		// Verificacion de datos de verificacion de pago
		res.setDatosCorrectos(datosCorrectos);

		return res;
	}

	private boolean coincidenDatosPago(final DatosPago almacenados, final DatosVerificarPago solicitados) {
		return solicitados == null ||
				(
						coincidenTextos(almacenados.getSujetoPasivoNif(), solicitados.getSujetoPasivoNif())
						&& coincidenTextos(almacenados.getSujetoPasivoNombre(), solicitados.getSujetoPasivoNombre())
						&& coincidenTextos(almacenados.getModelo(), solicitados.getModelo())
						&& coincidenTextos(almacenados.getConcepto(), solicitados.getConcepto())
						&& coincidenTextos(almacenados.getTasaId(), solicitados.getTasaId())
						&& almacenados.getImporte() == solicitados.getImporte()
						&& almacenados.getMultiplicador() == solicitados.getMultiplicador()
				);
	}

	private boolean coincidenTextos(final String almacenado, final String solicitado) {
		return StringUtils.equalsIgnoreCase(StringUtils.trim(almacenado), StringUtils.trim(solicitado));
	}



}
