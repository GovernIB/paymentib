package es.caib.paymentib.core.service.repository.dao;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;

import es.caib.paymentib.core.api.exception.InicioPagoException;
import es.caib.paymentib.plugins.api.IPasarelaPagoPlugin;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import es.caib.paymentib.core.api.exception.ConfiguracionException;
import es.caib.paymentib.core.api.exception.FaltanDatosException;
import es.caib.paymentib.core.api.exception.NoExisteSesionPagoException;
import es.caib.paymentib.core.api.model.pago.DatosSesionPago;
import es.caib.paymentib.core.api.model.pago.FiltroPago;
import es.caib.paymentib.core.api.model.pago.MetodoPagoPasarela;
import es.caib.paymentib.core.api.model.types.TypeFiltroFecha;
import es.caib.paymentib.core.service.component.ConfiguracionComponent;
import es.caib.paymentib.core.service.repository.model.JPagoE;
import es.caib.paymentib.plugins.api.DatosPago;
import es.caib.paymentib.plugins.api.TypeEstadoPago;

@Repository("pagoDao")
public class PagoDaoImpl implements PagoDao {

	/** EntityManager. */
	@PersistenceContext
	private EntityManager entityManager;

	/** Configuracion. */
	@Autowired
	private ConfiguracionComponent config;

	public PagoDaoImpl() {
		super();
	}

	/*
	 * (non-Javadoc)
	 *
	 * @see es.caib.paymentib.core.service.repository.dao.PagoDao#getAllByFiltro(
	 * java. lang.String)
	 */
	@Override
	public List<DatosSesionPago> getAllByFiltro(final String filtro, final Date fechaDesde, final Date fechaHasta,
			final TypeFiltroFecha tipoFecha, final String filtroClaveTramitacion, final String filtroTramite, final Integer filtroVersion,
				final String filtroPasarela, final String filtroEntidad, final String filtroAplicacion, final String filtroLocATIB,
				final MetodoPagoPasarela filtroMetodoPago, final String filtroIdentificador,
				final TypeEstadoPago filtroEstado, final Double filtroImporte,
				final String filtroNIF, final String filtroNombre, final Integer filtroUnidades) {
		return listarPagos(filtro, fechaDesde, fechaHasta, tipoFecha, filtroClaveTramitacion, filtroTramite,
							filtroVersion, filtroPasarela, filtroEntidad, filtroAplicacion, filtroLocATIB,
							filtroMetodoPago, filtroIdentificador, filtroEstado, filtroImporte,
							filtroNIF, filtroNombre, filtroUnidades);
	}

	@Override
	public List<String> getPasarelas() {
		return listarPasarelas();
	}

	@Override
	public List<String> getEntidades() {
		return listarEntidades();
	}

	@Override
	public List<String> getAplicaciones() {
		return listarAplicaciones();
	}

	@Override
	public List<MetodoPagoPasarela> getMetodosPago() {
		return listarMetodosPago();
	}

	/*
	 * (non-Javadoc)
	 *
	 * @see es.caib.paymentib.core.service.repository.dao.PagoDao#getAll()
	 */
	@Override
	public List<DatosSesionPago> getAll() {
		return listarPagos(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
	}

	@Override
	public String create(final String pasarelaId, final DatosPago datosPago, final String urlCallbackAppOrigen,
			final String tokenAcceso) {

		final JPagoE jo = new JPagoE();
		jo.setIdentificador(generarId());
		jo.setPasarelaId(pasarelaId);
		jo.setEstado(TypeEstadoPago.NO_INICIADO.toString());
		jo.setFechaCreacion(new Date());
		jo.setIdioma(datosPago.getIdioma().toString());
		jo.setAplicacionId(datosPago.getAplicacionId());
		jo.setEntidadId(datosPago.getEntidadId());
		jo.setOrganoId(datosPago.getOrganismoId());
		jo.setSujetoPasivoNif(datosPago.getSujetoPasivoNif());
		jo.setSujetoPasivoNombre(datosPago.getSujetoPasivoNombre());
		jo.setDetallePago(datosPago.getDetallePago());
		jo.setModelo(datosPago.getModelo());
		jo.setConcepto(datosPago.getConcepto());
		jo.setTasaId(datosPago.getTasaId());
		jo.setImporte(datosPago.getImporte());
		jo.setMultiplicador(datosPago.getMultiplicador());
		jo.setUrlCallbackOrigen(urlCallbackAppOrigen);
		jo.setToken(tokenAcceso);
		jo.setMetodosPago(datosPago.getMetodosPago());
		jo.setIdTramite(datosPago.getIdTramite());
		jo.setVersionTramite(datosPago.getVersionTramite());

		entityManager.persist(jo);

		return jo.getIdentificador();
	}

	@Override
	public void iniciar(final String identificador, final String localizador, final String token, final String entidadPagoId) {
		// Realizamos update protegiendo que nos haya establecido el localizador antes
		String jql = "UPDATE JPagoE p SET p.estado = :estado, p.localizador = :localizador, " +
				"p.token = :token, p.metodoPagoSeleccionado = :metodoPagoSeleccionado " +
				"WHERE p.identificador = :identificador and p.localizador is null";
		Query query = entityManager.createQuery(jql);
		query.setParameter("estado", TypeEstadoPago.DESCONOCIDO.toString());
		query.setParameter("localizador", localizador);
		query.setParameter("token", token);
		query.setParameter("metodoPagoSeleccionado", entidadPagoId);
		query.setParameter("identificador", identificador);
		int updateCount = query.executeUpdate();
		if (updateCount == 0) {
			// No se ha realizado el update, localizador ya estaba establecido
			throw new InicioPagoException(identificador, "No se ha podido actualizar pago " + identificador + " con localizador " + localizador + ": no existe pago o el pago ya tiene localizador asignado");
		}
	}

	@Override
	public void actualizarEstado(String identificador, TypeEstadoPago estado, Date fechaPago, String codigoErrorPasarela, String mensajeErrorPasarela) {
		final JPagoE jp = getJPagoByIdentificador(identificador);
		jp.setEstado(estado.toString());
		jp.setCodigoErrorPasarela(codigoErrorPasarela);
		jp.setMensajeErrorPasarela(StringUtils.substring(mensajeErrorPasarela, 0, 500));
		jp.setFechaPago(fechaPago);
		entityManager.persist(jp);
	}

	@Override
	public void verificadoPagoExterno(String identificador, String localizador, Date fechaPago) {
		final JPagoE jp = getJPagoByIdentificador(identificador);
		jp.setEstado(TypeEstadoPago.PAGADO.toString());
		jp.setMetodoPagoSeleccionado(IPasarelaPagoPlugin.ENTIDAD_PAGO_EXTERNO);
		jp.setLocalizador(localizador);
		jp.setFechaPago(fechaPago);
		entityManager.persist(jp);
	}

	@Override
	public void actualizarMensajeError(final String identificador, final String mensajeError) {
		// Actualiza msg error sin cambiar estado
		final JPagoE jp = getJPagoByIdentificador(identificador);
		jp.setCodigoErrorPasarela("**");
		jp.setMensajeErrorPasarela(StringUtils.substring(mensajeError, 0, 500));
		entityManager.persist(jp);
	}

	@Override
	public DatosSesionPago getByToken(final String tokenSesion) {
		DatosSesionPago dp = null;
		// Recuperamos pago por token
		final Query query = entityManager.createQuery("SELECT p FROM JPagoE p WHERE p.token = :token");
		query.setParameter("token", tokenSesion);
		final List<JPagoE> results = query.getResultList();
		if (!results.isEmpty()) {
			final JPagoE jp = results.get(0);
			dp = jp.toModel();
			// Reseteamos token para evitar reusarlo
			jp.setToken(null);
			entityManager.persist(jp);
		}
		return dp;
	}

	@Override
	public DatosSesionPago getByIdentificador(final String identificador) {
		DatosSesionPago dp = null;
		final JPagoE jp = getJPagoByIdentificador(identificador);
		if (jp != null) {
			dp = jp.toModel();
		}
		return dp;
	}

	@SuppressWarnings("unchecked")
	private List<DatosSesionPago> listarPagos(final String filtro, final Date fechaDesde, final Date fechaHasta,
			final TypeFiltroFecha tipoFecha, final String filtroClaveTramitacion, final String filtroTramite,
					final Integer filtroVersion, final String filtroPasarela, final String filtroEntidad,
					final String filtroAplicacion, final String filtroLocATIB, final MetodoPagoPasarela filtroMetodoPago,
					final String filtroIdentificador, final TypeEstadoPago filtroEstado, final Double filtroImporte,
					final String filtroNIF, final String filtroNombre, final Integer filtroUnidades) {
		final List<DatosSesionPago> listaPagos = new ArrayList<>();

		final String sqlSelect = "SELECT p FROM JPagoE p ";
		final String sqlSelectCount = "SELECT COUNT(p) FROM JPagoE p ";

		final StringBuilder sqlWhere = new StringBuilder();

		if (StringUtils.isNotBlank(filtro)) {
			sqlWhere.append(" (LOWER(p.concepto) LIKE :filtro") //LOWER(p.aplicacionId) LIKE :filtro OR
					.append(" OR LOWER(p.detallePago) LIKE :filtro")  // OR LOWER(p.entidadId) LIKE :filtro
					.append(" OR LOWER(p.estado) LIKE :filtro OR LOWER(p.identificador) LIKE :filtro")
					.append(" OR LOWER(p.localizador) LIKE :filtro OR LOWER(p.sujetoPasivoNif) LIKE :filtro")
					.append(" OR LOWER(p.sujetoPasivoNombre) LIKE :filtro OR LOWER(p.organoId) LIKE :filtro")
					.append(" OR LOWER(p.tasaId) LIKE :filtro ")  //OR LOWER(p.pasarelaId) LIKE :filtro
					.append(" OR LOWER(p.modelo) LIKE :filtro OR LOWER(p.urlCallbackOrigen) LIKE :filtro")
					.append(" OR LOWER(p.usuarioConfirmacion) LIKE :filtro) ");
		}

		if ((fechaDesde != null || fechaHasta != null) && tipoFecha != null) {

			String sqlFecha = null;
			if (TypeFiltroFecha.CREACION.equals(tipoFecha)) {
				sqlFecha = "fechaCreacion";
			} else if (TypeFiltroFecha.PAGO.equals(tipoFecha)) {
				sqlFecha = "fechaPago";
			}

			if (fechaDesde != null) {
				if (sqlWhere.length() > 0) {
					sqlWhere.append(" AND ");
				}

				sqlWhere.append(" p.").append(sqlFecha).append(" >= :fechaDesde ");

			}
			if (fechaHasta != null) {
				if (sqlWhere.length() > 0) {
					sqlWhere.append(" AND ");
				}

				sqlWhere.append(" p.").append(sqlFecha).append(" <= :fechaHasta ");
			}

		}

		if (StringUtils.isNotBlank(filtroClaveTramitacion)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.detallePago) LIKE :filtroClaveTramitacion");

		}

		if (StringUtils.isNotBlank(filtroTramite)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.idTramite) LIKE :filtroTramite");

		}

		if (filtroVersion != null) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" p.versionTramite = :filtroVersion");

		}

		if (StringUtils.isNotBlank(filtroPasarela)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.pasarelaId) LIKE :filtroPasarela");

		}

		if (StringUtils.isNotBlank(filtroEntidad)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.entidadId) LIKE :filtroEntidad");

		}

		if (StringUtils.isNotBlank(filtroAplicacion)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.aplicacionId) LIKE :filtroAplicacion");

		}

		if (StringUtils.isNotBlank(filtroLocATIB)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.localizador) LIKE :filtroLocATIB");

		}

		if (filtroMetodoPago != null) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			if (filtroMetodoPago.isNoInformado()) {
				sqlWhere.append(" (p.metodoPagoSeleccionado IS NULL OR p.metodoPagoSeleccionado = '')");
			}else {
				sqlWhere.append(" LOWER(p.pasarelaId) = :filtroPasarelaMetodoPago")
						.append(" AND LOWER(p.metodoPagoSeleccionado) = :filtroMetodoPago");
			}

		}

		if (StringUtils.isNotBlank(filtroIdentificador)) {
	        if (sqlWhere.length() > 0) sqlWhere.append(" AND ");
	        sqlWhere.append(" LOWER(p.identificador) LIKE :filtroIdentificador");
	    }

		if (StringUtils.isNotBlank(filtroNIF)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.sujetoPasivoNif) LIKE :filtroNIF");
		}

		if (StringUtils.isNotBlank(filtroNombre)) {
			if (sqlWhere.length() > 0) {
				sqlWhere.append(" AND ");
			}

			sqlWhere.append(" LOWER(p.sujetoPasivoNombre) LIKE :filtroNombre");
		}

		if (filtroEstado != null) {
	        if (sqlWhere.length() > 0) sqlWhere.append(" AND ");
	        sqlWhere.append(" p.estado = :filtroEstado");
	    }

		if (filtroImporte != null) {
	        if (sqlWhere.length() > 0) sqlWhere.append(" AND ");
	        sqlWhere.append(" p.importe = :filtroImporte");
	    }

		if (filtroUnidades != null) {
			if (sqlWhere.length() > 0) sqlWhere.append(" AND ");
			sqlWhere.append(" p.multiplicador = :filtroUnidades");
		}

		if (sqlWhere.length() > 0) {
			sqlWhere.insert(0, " WHERE");
		}

		final String sqlOrder = " ORDER BY p.codigo";

		final Query queryCount = entityManager.createQuery(sqlSelectCount + sqlWhere);

		if (StringUtils.isNotBlank(filtro)) {
			queryCount.setParameter("filtro", "%" + filtro.toLowerCase() + "%");
		}

		if ((fechaDesde != null || fechaHasta != null) && tipoFecha != null) {
			if (fechaDesde != null) {
				queryCount.setParameter("fechaDesde", fechaDesde);
			}
			if (fechaHasta != null) {
				queryCount.setParameter("fechaHasta", fechaHasta);
			}
		}

		if (StringUtils.isNotBlank(filtroClaveTramitacion) || StringUtils.isNotBlank(filtroTramite) || filtroVersion != null) {
			if (StringUtils.isNotBlank(filtroClaveTramitacion)) {
				queryCount.setParameter("filtroClaveTramitacion", "%" + filtroClaveTramitacion.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroTramite)) {
				queryCount.setParameter("filtroTramite", "%" + filtroTramite.toLowerCase() + "%");
			}
			if (filtroVersion != null) {
				queryCount.setParameter("filtroVersion", filtroVersion);
			}
		}

		if (StringUtils.isNotBlank(filtroPasarela) || StringUtils.isNotBlank(filtroEntidad)
				|| StringUtils.isNotBlank(filtroAplicacion) || StringUtils.isNotBlank(filtroLocATIB)
				|| filtroMetodoPago != null) {
			if (StringUtils.isNotBlank(filtroPasarela)) {
				queryCount.setParameter("filtroPasarela", "%" + filtroPasarela.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroEntidad)) {
				queryCount.setParameter("filtroEntidad", "%" + filtroEntidad.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroAplicacion)) {
				queryCount.setParameter("filtroAplicacion", "%" + filtroAplicacion.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroLocATIB)) {
				queryCount.setParameter("filtroLocATIB", "%" + filtroLocATIB.toLowerCase() + "%");
			}
			if (filtroMetodoPago != null && !filtroMetodoPago.isNoInformado()) {
				queryCount.setParameter("filtroPasarelaMetodoPago", filtroMetodoPago.getPasarelaId().toLowerCase());
				queryCount.setParameter("filtroMetodoPago", filtroMetodoPago.getMetodoPagoId().toLowerCase());
			}
		}

		if (StringUtils.isNotBlank(filtroIdentificador)) {
			queryCount.setParameter("filtroIdentificador", "%" + filtroIdentificador.toLowerCase() + "%");
		}

		if (StringUtils.isNotBlank(filtroNIF)) {
			queryCount.setParameter("filtroNIF", "%" + filtroNIF.toLowerCase() + "%");
		}

		if (StringUtils.isNotBlank(filtroNombre)) {
			queryCount.setParameter("filtroNombre", "%" + filtroNombre.toLowerCase() + "%");
		}

		if (filtroEstado != null) {
			queryCount.setParameter("filtroEstado", filtroEstado.toString());
		}

		if (filtroImporte != null) {
	        long importeCalculado = Math.round(filtroImporte * 100);
	        int importeEnCentimos = (int) importeCalculado;
	        queryCount.setParameter("filtroImporte", importeEnCentimos);
	    }

		if (filtroUnidades != null) {
			queryCount.setParameter("filtroUnidades", filtroUnidades);
		}

		//final Long nfilas = (Long) queryCount.getSingleResult();

		/*if (nfilas > Constantes.MAX_NUM_PAGOS) {
			throw new MaxNumFilasException(String.valueOf(nfilas) + " recuperadas");
		}*/

		final Query query = entityManager.createQuery(sqlSelect + sqlWhere + sqlOrder);

		if (StringUtils.isNotBlank(filtro)) {
			query.setParameter("filtro", "%" + filtro.toLowerCase() + "%");
		}

		if ((fechaDesde != null || fechaHasta != null) && tipoFecha != null) {
			if (fechaDesde != null) {
				query.setParameter("fechaDesde", fechaDesde);
			}
			if (fechaHasta != null) {
				query.setParameter("fechaHasta", fechaHasta);
			}
		}

		if (StringUtils.isNotBlank(filtroClaveTramitacion) || StringUtils.isNotBlank(filtroTramite) || filtroVersion != null) {
			if (StringUtils.isNotBlank(filtroClaveTramitacion)) {
				query.setParameter("filtroClaveTramitacion", "%" + filtroClaveTramitacion.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroTramite)) {
				query.setParameter("filtroTramite", "%" + filtroTramite.toLowerCase() + "%");
			}
			if (filtroVersion != null) {
				query.setParameter("filtroVersion", filtroVersion);
			}
		}

		if (StringUtils.isNotBlank(filtroPasarela) || StringUtils.isNotBlank(filtroEntidad)
				|| StringUtils.isNotBlank(filtroAplicacion) || StringUtils.isNotBlank(filtroLocATIB)
				|| filtroMetodoPago != null) {
			if (StringUtils.isNotBlank(filtroPasarela)) {
				query.setParameter("filtroPasarela", "%" + filtroPasarela.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroEntidad)) {
				query.setParameter("filtroEntidad", "%" + filtroEntidad.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroAplicacion)) {
				query.setParameter("filtroAplicacion", "%" + filtroAplicacion.toLowerCase() + "%");
			}
			if (StringUtils.isNotBlank(filtroLocATIB)) {
				query.setParameter("filtroLocATIB", "%" + filtroLocATIB.toLowerCase() + "%");
			}
			if (filtroMetodoPago != null && !filtroMetodoPago.isNoInformado()) {
				query.setParameter("filtroPasarelaMetodoPago", filtroMetodoPago.getPasarelaId().toLowerCase());
				query.setParameter("filtroMetodoPago", filtroMetodoPago.getMetodoPagoId().toLowerCase());
			}
		}

		if (StringUtils.isNotBlank(filtroIdentificador)) {
	        query.setParameter("filtroIdentificador", "%" + filtroIdentificador.toLowerCase() + "%");
	    }

		if (StringUtils.isNotBlank(filtroNIF)) {
			query.setParameter("filtroNIF", "%" + filtroNIF.toLowerCase() + "%");
		}

		if (StringUtils.isNotBlank(filtroNombre)) {
			query.setParameter("filtroNombre", "%" + filtroNombre.toLowerCase() + "%");
		}

	    if (filtroEstado != null) {
	        query.setParameter("filtroEstado", filtroEstado.toString());
	    }

	    if (filtroImporte != null) {
	        long importeCalculado = Math.round(filtroImporte * 100);
	        int importeEnCentimos = (int) importeCalculado;
	        query.setParameter("filtroImporte", importeEnCentimos);
	    }

		if (filtroUnidades != null) {
			query.setParameter("filtroUnidades", filtroUnidades);
		}

		final List<JPagoE> results = query.getResultList();

		if (results != null && !results.isEmpty()) {
			for (final JPagoE jPago : results) {
				final DatosSesionPago pago = jPago.toModel();
				listaPagos.add(pago);
			}
		}

		return listaPagos;
	}

	@SuppressWarnings("unchecked")
	private List<String> listarPasarelas() {

		final List<String> listaPasarelas = new ArrayList<>();

		final String sqlSelect = "SELECT DISTINCT(p.pasarelaId) FROM JPagoE p ";
		final String sqlSelectCount = "SELECT COUNT(p) FROM JPagoE p ";

		final StringBuilder sqlWhere = new StringBuilder();

		if (sqlWhere.length() > 0) {
			sqlWhere.insert(0, " WHERE");
		}

		final String sqlOrder = " ORDER BY p.pasarelaId";

		/*final Query queryCount = entityManager.createQuery(sqlSelectCount + sqlWhere);

		final Long nfilas = (Long) queryCount.getSingleResult();

		if (nfilas > Constantes.MAX_NUM_PAGOS) {
			throw new MaxNumFilasException(String.valueOf(nfilas) + " recuperadas");
		}*/

		final Query query = entityManager.createQuery(sqlSelect + sqlWhere + sqlOrder);

		final List<String> results = query.getResultList();

		if (results != null && !results.isEmpty()) {
			for (final String pasarela : results) {
				listaPasarelas.add(pasarela);
			}
		}

		return listaPasarelas;
	}

	@SuppressWarnings("unchecked")
	private List<String> listarEntidades() {
		final List<String> listaEntidades = new ArrayList<>();

		final String sqlSelect = "SELECT DISTINCT(p.entidadId) FROM JPagoE p ";
		//final String sqlSelectCount = "SELECT COUNT(p) FROM JPagoE p ";

		final StringBuilder sqlWhere = new StringBuilder();

		if (sqlWhere.length() > 0) {
			sqlWhere.insert(0, " WHERE");
		}

		final String sqlOrder = " ORDER BY p.entidadId";

		//final Query queryCount = entityManager.createQuery(sqlSelectCount + sqlWhere);

		//final Long nfilas = (Long) queryCount.getSingleResult();

		/*if (nfilas > Constantes.MAX_NUM_PAGOS) {
			throw new MaxNumFilasException(String.valueOf(nfilas) + " recuperadas");
		}*/

		final Query query = entityManager.createQuery(sqlSelect + sqlWhere + sqlOrder);

		final List<String> results = query.getResultList();

		if (results != null && !results.isEmpty()) {
			for (final String entidad : results) {
				listaEntidades.add(entidad);
			}
		}

		return listaEntidades;
	}

	@SuppressWarnings("unchecked")
	private List<String> listarAplicaciones() {
		final List<String> listaAplicaciones = new ArrayList<>();

		final String sqlSelect = "SELECT DISTINCT(p.aplicacionId) FROM JPagoE p ";
		final String sqlSelectCount = "SELECT COUNT(p) FROM JPagoE p ";

		final StringBuilder sqlWhere = new StringBuilder();

		if (sqlWhere.length() > 0) {
			sqlWhere.insert(0, " WHERE");
		}

		final String sqlOrder = " ORDER BY p.aplicacionId";

		/*final Query queryCount = entityManager.createQuery(sqlSelectCount + sqlWhere);

		final Long nfilas = (Long) queryCount.getSingleResult();

		if (nfilas > Constantes.MAX_NUM_PAGOS) {
			throw new MaxNumFilasException(String.valueOf(nfilas) + " recuperadas");
		}*/

		final Query query = entityManager.createQuery(sqlSelect + sqlWhere + sqlOrder);

		final List<String> results = query.getResultList();

		if (results != null && !results.isEmpty()) {
			for (final String aplicacion : results) {
				listaAplicaciones.add(aplicacion);
			}
		}

		return listaAplicaciones;
	}

	@SuppressWarnings("unchecked")
	private List<MetodoPagoPasarela> listarMetodosPago() {
		final String jpql = "SELECT DISTINCT p.pasarelaId, p.metodoPagoSeleccionado FROM JPagoE p "
				+ "WHERE p.pasarelaId IS NOT NULL AND p.metodoPagoSeleccionado IS NOT NULL "
				+ "ORDER BY p.pasarelaId, p.metodoPagoSeleccionado";
		final List<Object[]> resultados = entityManager.createQuery(jpql).getResultList();
		final List<MetodoPagoPasarela> listaMetodosPago = new ArrayList<>();
		for (final Object[] resultado : resultados) {
			final String pasarelaId = (String) resultado[0];
			final String metodoPagoId = (String) resultado[1];
			if (StringUtils.isNotEmpty(pasarelaId) && StringUtils.isNotEmpty(metodoPagoId)) {
				listaMetodosPago.add(new MetodoPagoPasarela(pasarelaId, metodoPagoId));
			}
		}
		return listaMetodosPago;
	}

	private JPagoE getJPagoByIdentificador(final String identificador) {
		JPagoE jp = null;
		// Recuperamos pago por token
		final Query query = entityManager.createQuery("SELECT p FROM JPagoE p WHERE p.identificador = :identificador");
		query.setParameter("identificador", identificador);
		final List<JPagoE> results = query.getResultList();
		if (!results.isEmpty()) {
			jp = results.get(0);
		}
		return jp;
	}

	@Override
	public DatosSesionPago getByCodigo(final Long codigo) {
		DatosSesionPago pago = null;

		if (codigo == null) {
			throw new FaltanDatosException("Falta el codigo");
		}

		final JPagoE jPagoE = entityManager.find(JPagoE.class, codigo);

		if (jPagoE == null) {
			throw new NoExisteSesionPagoException(String.valueOf(codigo));
		} else {
			pago = jPagoE.toModel();
		}

		return pago;
	}

	@Override
	public DatosSesionPago getByLocalizador(final String localizador) {
		DatosSesionPago pago = null;

		if (localizador == null) {
			throw new FaltanDatosException("Falta el localizador");
		}

		JPagoE jp = null;
		// Recuperamos pago por localizador
		final Query query = entityManager.createQuery("SELECT p FROM JPagoE p WHERE p.localizador = :localizador");
		query.setParameter("localizador", localizador);
		final List<JPagoE> results = query.getResultList();
		if (!results.isEmpty()) {
			jp = results.get(0);
		}

		if (jp != null) {
			pago = jp.toModel();
		}

		return pago;
	}

	@Override
	public void purgar(final int dias) {

		final Calendar cal = Calendar.getInstance();
		cal.setTime(new Date());
		cal.add(Calendar.DATE, dias * -1);
		final Date fcLimite = cal.getTime();

		final String sql = "DELETE FROM JPagoE t WHERE t.fechaCreacion < :fecha";
		final Query query = entityManager.createQuery(sql);
		query.setParameter("fecha", fcLimite);
		query.executeUpdate();

	}

	@Override
	public void confirmarPago(final String identificador, final Date fechaPago, final String usuario) {
		final JPagoE jp = getJPagoByIdentificador(identificador);
		if (jp != null) {
			jp.setEstado(TypeEstadoPago.PAGADO.toString());
			jp.setFechaPago(fechaPago);
			jp.setUsuarioConfirmacion(usuario);
			entityManager.merge(jp);
		}
	}

	@Override
	public void seleccionarPagoExterno(String identificador){
		final JPagoE jp = getJPagoByIdentificador(identificador);
		if (jp != null) {
			jp.setMetodoPagoSeleccionado(IPasarelaPagoPlugin.ENTIDAD_PAGO_EXTERNO);
			entityManager.merge(jp);
		}
	}

	@Override
	public void cancelarPagoExterno(String identificador){
		final JPagoE jp = getJPagoByIdentificador(identificador);
		if (jp != null) {
			jp.setMetodoPagoSeleccionado(null);
			entityManager.merge(jp);
		}
	}

	@Override
	public boolean iniciarRedireccionPasarelaPago(String identificador) {
		final String sql = "UPDATE JPagoE t SET t.iniciadaRedireccionPasarelaPagos = true WHERE t.identificador = :identificador AND t.iniciadaRedireccionPasarelaPagos = false";
		final Query query = entityManager.createQuery(sql);
		query.setParameter("identificador", identificador);
		int updateCount = query.executeUpdate();
		return (updateCount > 0);
	}

	/**
	 * Genera id pago: identiticador instalacion (3 letras) + 9 numeros a partir
	 * sql.
	 *
	 * @return id pago
	 */
	private String generarId() {

		final String prefix = config.obtenerPropiedadConfiguracion("idPago.prefijo");
		if (StringUtils.isBlank(prefix) || prefix.length() != 3) {
			throw new ConfiguracionException("La propiedad 'idPago.prefijo' debe tener 3 letras");
		}

		final String sqlSequence = config.obtenerPropiedadConfiguracion("idPago.sql");
		final Query query = entityManager.createNativeQuery(sqlSequence);
		final String numero = query.getSingleResult().toString();

		final String id = prefix + StringUtils.leftPad(numero, 9, "0");

		return id;
	}

	@Override
	public List<DatosSesionPago> getAllByFiltro(FiltroPago filtro, Date fechaDesde, Date fechaHasta, Long numPag,
			Long maxNumElem) {
		return listarPagosApi(filtro, fechaDesde, fechaHasta, numPag, maxNumElem);
	}

	@SuppressWarnings("unchecked")
	private List<DatosSesionPago> listarPagosApi(final FiltroPago filtro, final Date fechaDesde, final Date fechaHasta,
			Long numPag, Long maxNumElem) {
		final List<DatosSesionPago> listaPagos = new ArrayList<>();
		final String sqlSelect = "SELECT p FROM JPagoE p ";
		final String sqlSelectCount = "SELECT COUNT(p) FROM JPagoE p ";

		final StringBuilder sqlWhere = new StringBuilder();

		if (filtro != null) {
			sqlWhere.append(" 't' LIKE 't'");
			if (filtro.getAplicacion() != null && !filtro.getAplicacion().isEmpty()) {
				sqlWhere.append(" AND p.aplicacionId LIKE :aplicacion");
			}
			if (filtro.getNif() != null && !filtro.getNif().isEmpty()) {
				sqlWhere.append(" AND p.sujetoPasivoNif LIKE :nif");
			}
			if (filtro.getPasarela() != null && !filtro.getPasarela().isEmpty()) {
				sqlWhere.append(" AND p.pasarelaId LIKE :pasarela");
			}
			if (filtro.getEntidad() != null && !filtro.getEntidad().isEmpty()) {
				sqlWhere.append(" AND p.entidadId LIKE :entidad");
			}
			if (filtro.getFechaCre() != null) {
				sqlWhere.append(" AND p.fechaCreacion BETWEEN :feCre AND :feCre2");
			}
			if (filtro.getId() != null && !filtro.getId().isEmpty()) {
				sqlWhere.append(" AND p.identificador LIKE :id");
			}
			if (filtro.getNombre() != null && !filtro.getNombre().isEmpty()) {
				sqlWhere.append(" AND p.sujetoPasivoNombre LIKE :nombre");
			}
			if (filtro.getImporte() != null) {
				sqlWhere.append(" AND p.importe = :tasa");
			}
			if (filtro.getFechaPago() != null) {
				sqlWhere.append(" AND p.fechaPago BETWEEN :fePago AND :fePago2");
			}
			if (filtro.getEstado() != null && !filtro.getEstado().isEmpty()) {
				sqlWhere.append(" AND p.estado LIKE :estado");
			}
			if (filtro.getClaveTramitacion() != null && !filtro.getClaveTramitacion().isEmpty()) {
				sqlWhere.append(" AND p.detallePago LIKE :claveTramitacion");
			}
			if (filtro.getIdTramite() != null && !filtro.getIdTramite().isEmpty()) {
				sqlWhere.append(" AND p.idTramite LIKE :idTramite");
			}
			if (filtro.getVersionTramite() != null) {
				sqlWhere.append(" AND p.versionTramite = :versionTramite");
			}
		}

		if ((fechaDesde != null || fechaHasta != null)) {

			if (fechaDesde != null) {
				if (sqlWhere.length() > 0) {
					sqlWhere.append(" AND ");
				}

				sqlWhere.append(" p.").append("fechaCreacion").append(" >= :fechaDesde ");

			}
			if (fechaHasta != null) {
				if (sqlWhere.length() > 0) {
					sqlWhere.append(" AND ");
				}

				sqlWhere.append(" p.").append("fechaCreacion").append(" <= :fechaHasta ");
			}

		}

		if (sqlWhere.length() > 0) {
			sqlWhere.insert(0, "WHERE");
		}

		final String sqlOrder = " ORDER BY p.codigo";

		final Query queryCount = entityManager.createQuery(sqlSelectCount + sqlWhere);

		if (filtro != null) {
			if (filtro.getAplicacion() != null && !filtro.getAplicacion().isEmpty()) {
				queryCount.setParameter("aplicacion", "%" + filtro.getAplicacion() + "%");
			}
			if (filtro.getNif() != null && !filtro.getNif().isEmpty()) {
				queryCount.setParameter("nif", "%" + filtro.getNif() + "%");
			}
			if (filtro.getPasarela() != null && !filtro.getPasarela().isEmpty()) {
				queryCount.setParameter("pasarela", "%" + filtro.getPasarela() + "%");
			}
			if (filtro.getEntidad() != null && !filtro.getEntidad().isEmpty()) {
				queryCount.setParameter("entidad", "%" + filtro.getEntidad() + "%");
			}
			if (filtro.getFechaCre() != null) {
				Date oldDate = DateUtils.setHours(filtro.getFechaCre(), 0);
				queryCount.setParameter("feCre", oldDate);
				Date newDate = DateUtils.addHours(filtro.getFechaCre(), 21);
				newDate = DateUtils.addMinutes(newDate, 59);
				newDate = DateUtils.addSeconds(newDate, 59);
				queryCount.setParameter("feCre2", newDate);
			}
			if (filtro.getId() != null && !filtro.getId().isEmpty()) {
				queryCount.setParameter("id", "%" + filtro.getId() + "%");
			}
			if (filtro.getNombre() != null && !filtro.getNombre().isEmpty()) {
				queryCount.setParameter("nombre", "%" + filtro.getNombre() + "%");
			}
			if (filtro.getImporte() != null) {
				queryCount.setParameter("tasa", filtro.getImporte());
			}
			if (filtro.getFechaPago() != null) {
				Date oldDateP = DateUtils.setHours(filtro.getFechaPago(), 0);
				queryCount.setParameter("fePago", oldDateP);
				Date newDateP = DateUtils.addHours(filtro.getFechaPago(), 23);
				newDateP = DateUtils.addMinutes(newDateP, 59);
				newDateP = DateUtils.addSeconds(newDateP, 59);
				queryCount.setParameter("fePago2", newDateP);
			}
			if (filtro.getEstado() != null && !filtro.getEstado().isEmpty()) {
				queryCount.setParameter("estado", "%" + filtro.getEstado() + "%");
			}
			if (filtro.getClaveTramitacion() != null && !filtro.getClaveTramitacion().isEmpty()) {
				queryCount.setParameter("claveTramitacion", "%" + filtro.getClaveTramitacion() + "%");
			}
			if (filtro.getIdTramite() != null && !filtro.getIdTramite().isEmpty()) {
				queryCount.setParameter("idTramite", "%" + filtro.getIdTramite() + "%");
			}
			if (filtro.getVersionTramite() != null) {
				queryCount.setParameter("versionTramite", filtro.getVersionTramite());
			}
		}

		if ((fechaDesde != null || fechaHasta != null)) {
			if (fechaDesde != null) {
				queryCount.setParameter("fechaDesde", fechaDesde);
			}
			if (fechaHasta != null) {
				queryCount.setParameter("fechaHasta", fechaHasta);
			}
		}

		/*final Long nfilas = (Long) queryCount.getSingleResult();

		if (nfilas > Constantes.MAX_NUM_PAGOS) {
			throw new MaxNumFilasException(String.valueOf(nfilas) + " recuperadas");
		}*/

		final Query query = entityManager.createQuery(sqlSelect + sqlWhere + sqlOrder);

		if (filtro != null) {
			if (filtro.getAplicacion() != null && !filtro.getAplicacion().isEmpty()) {
				query.setParameter("aplicacion", "%" + filtro.getAplicacion() + "%");
			}
			if (filtro.getNif() != null && !filtro.getNif().isEmpty()) {
				query.setParameter("nif", "%" + filtro.getNif() + "%");
			}
			if (filtro.getPasarela() != null && !filtro.getPasarela().isEmpty()) {
				query.setParameter("pasarela", "%" + filtro.getPasarela() + "%");
			}
			if (filtro.getEntidad() != null && !filtro.getEntidad().isEmpty()) {
				query.setParameter("entidad", "%" + filtro.getEntidad() + "%");
			}
			if (filtro.getFechaCre() != null) {
				Date oldDate = DateUtils.setHours(filtro.getFechaCre(), 0);
				query.setParameter("feCre", oldDate);
				Date newDate = DateUtils.addHours(filtro.getFechaCre(), 23);
				newDate = DateUtils.addMinutes(newDate, 59);
				newDate = DateUtils.addSeconds(newDate, 59);
				query.setParameter("feCre2", newDate);
			}
			if (filtro.getId() != null && !filtro.getId().isEmpty()) {
				query.setParameter("id", "%" + filtro.getId() + "%");
			}
			if (filtro.getNombre() != null && !filtro.getNombre().isEmpty()) {
				query.setParameter("nombre", "%" + filtro.getNombre() + "%");
			}
			if (filtro.getImporte() != null) {
				query.setParameter("tasa", filtro.getImporte());
			}
			if (filtro.getFechaPago() != null) {
				Date oldDateP = DateUtils.setHours(filtro.getFechaPago(), 0);
				query.setParameter("fePago", oldDateP);
				Date newDateP = DateUtils.addHours(filtro.getFechaPago(), 21);
				newDateP = DateUtils.addMinutes(newDateP, 59);
				newDateP = DateUtils.addSeconds(newDateP, 59);
				query.setParameter("fePago2", newDateP);
			}
			if (filtro.getEstado() != null && !filtro.getEstado().isEmpty()) {
				query.setParameter("estado", "%" + filtro.getEstado() + "%");
			}
			if (filtro.getClaveTramitacion() != null && !filtro.getClaveTramitacion().isEmpty()) {
				query.setParameter("claveTramitacion", "%" + filtro.getClaveTramitacion() + "%");
			}
			if (filtro.getIdTramite() != null && !filtro.getIdTramite().isEmpty()) {
				query.setParameter("idTramite", "%" + filtro.getIdTramite() + "%");
			}
			if (filtro.getVersionTramite() != null) {
				query.setParameter("versionTramite", filtro.getVersionTramite());
			}
		}

		if ((fechaDesde != null || fechaHasta != null)) {
			if (fechaDesde != null) {
				query.setParameter("fechaDesde", fechaDesde);
			}
			if (fechaHasta != null) {
				query.setParameter("fechaHasta", fechaHasta);
			}
		}

		final List<JPagoE> results = query.getResultList();

		if (results != null && !results.isEmpty()) {
			if (numPag == null || numPag == 0 || maxNumElem == null || maxNumElem == 0) {
				for (final JPagoE jPago : results) {
					final DatosSesionPago pago = jPago.toModel();
					listaPagos.add(pago);
				}
			} else {
				Long elI = (numPag - 1) * maxNumElem;
				Long elF = elI + maxNumElem;
				for (int i = elI.intValue(); i < elF && i < results.size(); i++) {
					final JPagoE jPago = results.get(i);
					final DatosSesionPago pago = jPago.toModel();
					listaPagos.add(pago);
				}
			}
		}

		return listaPagos;
	}
}
