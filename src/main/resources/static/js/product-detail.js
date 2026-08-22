
(function () {
    const root = document.getElementById('productRoot');
    if (!root) return;
    const productId = root.dataset.productId;
    const sizesContainer = document.getElementById('sizesContainer');
    const colorsContainer = document.getElementById('colorsContainer');
    const availabilityMessage = document.getElementById('availabilityMessage');
    const addToCartBtn = document.getElementById('addToCartBtn');

    const qtyDecrease = document.getElementById('qtyDecrease');
    const qtyIncrease = document.getElementById('qtyIncrease');
    const qtyValue = document.getElementById('qtyValue');
    const qtyHint = document.getElementById('qtyHint');

    let dataMap = null;
    let selectedSize = null;
    let selectedColor = null; // keep as raw string (may be name or id)
    let currentMax = 0;

    function setLoading(target, loading) {
        if (loading) target.classList.add('loading'); else target.classList.remove('loading');
    }

    function fetchInitial() {
        // Usar datos inyectados por Thymeleaf en window.productData
        if (window.productData && window.productData.productId == productId) {
            dataMap = window.productData;
            renderSizes(dataMap.sizes || []);
            renderColors(dataMap.colors || []);
            availabilityMessage.textContent = 'Selecciona talla y color para ver disponibilidad';
            resetQuantityControls();
        } else {
            availabilityMessage.textContent = 'No se encontró información de tallas y colores para este producto.';
            // deshabilitar controles
            sizesContainer.innerHTML = '<div class="option-btn disabled">Sin tallas disponibles</div>';
            colorsContainer.innerHTML = '<div class="option-btn disabled">Sin colores</div>';
            resetQuantityControls();
        }
    }

    function renderSizes(sizes) {
        sizesContainer.innerHTML = '';
        if (!sizes.length) {
            sizesContainer.innerHTML = '<div class="option-btn disabled">Sin tallas disponibles</div>';
            return;
        }
        sizes.forEach(s => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'option-btn';
            btn.dataset.sizeId = s.id;
            btn.textContent = s.name || s.descripcion || '';
            btn.addEventListener('click', onSizeClick);
            sizesContainer.appendChild(btn);
        });
    }

    function renderColors(colors) {
        colorsContainer.innerHTML = '';
        if (!colors.length) {
            colorsContainer.innerHTML = '<div class="option-btn disabled">Sin colores</div>';
            return;
        }
        colors.forEach(c => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'option-btn';
            btn.dataset.colorId = String(c.id);
            btn.dataset.colorName = c.name || '';
            btn.dataset.stock = '0';
            const sw = document.createElement('span');
            sw.className = 'color-swatch';
            if (c.hex) sw.style.background = c.hex; else sw.style.background = '#ccc';
            btn.appendChild(sw);
            const txt = document.createElement('span');
            txt.textContent = c.name || '';
            btn.appendChild(txt);
            btn.addEventListener('click', onColorClick);
            colorsContainer.appendChild(btn);
        });
    }

    function onSizeClick(e) {
        const btn = e.currentTarget;
        if (btn.classList.contains('disabled')) return;
        Array.from(sizesContainer.children).forEach(ch => ch.classList.remove('selected'));
        btn.classList.add('selected');
        selectedSize = parseInt(btn.dataset.sizeId, 10);
        selectedColor = null;
        Array.from(colorsContainer.children).forEach(ch => ch.classList.remove('selected'));
        updateColorsForSize(selectedSize);
        addToCartBtn.disabled = true;
        availabilityMessage.textContent = 'Selecciona color para la talla ' + btn.textContent;
        resetQuantityControls();
        setTimeout(() => {
            const firstAvailable = Array.from(colorsContainer.children).find(ch => !ch.classList.contains('disabled'));
            if (firstAvailable) {
                try {
                    firstAvailable.click();
                } catch (e) {
                }
            }
        }, 50);
    }

    function updateColorsForSize(sizeId) {
        if (!dataMap) return;
        const list = (dataMap.availabilityMap || {})[String(sizeId)] || [];
        const stockByColor = {};
        list.forEach(item => {
            const cid = item.colorId ?? item.color_id ?? item.id;
            stockByColor[String(cid)] = item.stock ?? 0;
        });
        Array.from(colorsContainer.children).forEach(ch => {
            const colorId = String(ch.dataset.colorId);
            const stock = stockByColor[colorId];
            ch.dataset.stock = (typeof stock !== 'undefined' ? stock : 0);
            if (typeof stock !== 'undefined' && stock > 0) {
                ch.classList.remove('disabled');
                ch.setAttribute('aria-disabled', 'false');
            } else {
                ch.classList.add('disabled');
                ch.setAttribute('aria-disabled', 'true');
            }
            ch.classList.remove('selected');
        });
    }

    function onColorClick(e) {
        const btn = e.currentTarget;
        if (btn.classList.contains('disabled')) return;
        if (!selectedSize) {
            availabilityMessage.textContent = 'Selecciona primero una talla';
            return;
        }
        Array.from(colorsContainer.children).forEach(ch => ch.classList.remove('selected'));
        btn.classList.add('selected');
        selectedColor = btn.dataset.colorId;
        disableQuantityControls();
        const ds = btn.dataset.stock;
        const dsNum = (typeof ds !== 'undefined' && ds !== null) ? (parseInt(ds, 10) || 0) : null;
        if (dsNum !== null && dsNum > 0) {
            currentMax = dsNum;
            availabilityMessage.textContent = `Disponible: ${currentMax} unidades`;
            const prevQty = parseInt(qtyValue.textContent, 10) || 1;
            const newQty = Math.min(Math.max(1, prevQty), Math.max(1, currentMax));
            qtyValue.textContent = String(newQty);
            qtyHint.textContent = `Max: ${currentMax}`;
            updateQuantityButtons();
            addToCartBtn.disabled = false;
            return;
        }
        const localStock = getStockFromMap(selectedSize, selectedColor);
        if (localStock !== null) {
            currentMax = localStock;
            if (currentMax > 0) {
                availabilityMessage.textContent = `Disponible: ${currentMax} unidades`;
                const prevQty = parseInt(qtyValue.textContent, 10) || 1;
                const newQty = Math.min(Math.max(1, prevQty), Math.max(1, currentMax));
                qtyValue.textContent = String(newQty);
                qtyHint.textContent = `Max: ${currentMax}`;
                updateQuantityButtons();
                addToCartBtn.disabled = false;
            } else {
                availabilityMessage.textContent = 'Sin stock para la combinación seleccionada';
                currentMax = 0;
                resetQuantityControls();
                addToCartBtn.disabled = true;
                qtyHint.textContent = 'Max: -';
            }
            checkAvailability(selectedSize, selectedColor);
        } else {
            checkAvailability(selectedSize, selectedColor);
        }
    }

    function getStockFromMap(sizeId, colorId) {
        if (!dataMap || !dataMap.availabilityMap) return null;
        const list = dataMap.availabilityMap[String(sizeId)];
        if (!list) return null;
        for (let i = 0; i < list.length; i++) {
            const it = list[i];
            const cid = String(it.colorId ?? it.color_id ?? it.id ?? it.color);
            const sid = String(colorId);
            if (cid === sid) {
                const s = it.stock ?? it.stocks ?? 0;
                return parseInt(s, 10) || 0;
            }
        }
        return null;
    }

    function checkAvailability(sizeId, colorId) {
        // Revisar disponibilidad usando el mapa local inyectado
        availabilityMessage.textContent = 'Verificando disponibilidad...';
        const localStock = getStockFromMap(sizeId, colorId);
        if (localStock !== null) {
            if (localStock > 0) {
                currentMax = localStock;
                availabilityMessage.textContent = `Disponible: ${currentMax} unidades`;
                const prevQty = parseInt(qtyValue.textContent, 10) || 1;
                const newQty = Math.min(Math.max(1, prevQty), Math.max(1, currentMax));
                qtyValue.textContent = String(newQty);
                qtyHint.textContent = `Max: ${currentMax}`;
                updateQuantityButtons();
                addToCartBtn.disabled = false;
            } else {
                availabilityMessage.textContent = 'Sin stock para la combinación seleccionada';
                currentMax = 0;
                resetQuantityControls();
                addToCartBtn.disabled = true;
                qtyHint.textContent = 'Max: -';
            }
        } else {
            availabilityMessage.textContent = 'No disponible la información de stock para esta combinación';
            currentMax = 0;
            resetQuantityControls();
            addToCartBtn.disabled = true;
            qtyHint.textContent = 'Max: -';
        }
        syncQuantityButtonClasses();
    }

    function updateQuantityButtons() {
        const qty = parseInt(qtyValue.textContent, 10) || 1;
        setBtnEnabled(qtyDecrease, qty > 1);
        setBtnEnabled(qtyIncrease, currentMax > 0 && qty < currentMax);
        if (currentMax <= 0) {
            setBtnEnabled(qtyDecrease, false);
            setBtnEnabled(qtyIncrease, false);
        }
        addToCartBtn.disabled = !(currentMax > 0 && qty <= currentMax && selectedSize && selectedColor);
        syncQuantityButtonClasses();
    }

    function setBtnEnabled(btn, enabled) {
        if (!btn) return;
        btn.disabled = !enabled;
        if (enabled) btn.classList.remove('disabled'); else btn.classList.add('disabled');
    }

    function syncQuantityButtonClasses() {
        if (qtyDecrease) {
            if (qtyDecrease.disabled) qtyDecrease.classList.add('disabled'); else qtyDecrease.classList.remove('disabled');
        }
        if (qtyIncrease) {
            if (qtyIncrease.disabled) qtyIncrease.classList.add('disabled'); else qtyIncrease.classList.remove('disabled');
        }
    }

    function resetQuantityControls() {
        currentMax = 0;
        qtyValue.textContent = '1';
        qtyHint.textContent = 'Max: -';
        setBtnEnabled(qtyDecrease, false);
        setBtnEnabled(qtyIncrease, false);
    }

    function disableQuantityControls() {
        setBtnEnabled(qtyDecrease, false);
        setBtnEnabled(qtyIncrease, false);
    }

    function ensureCurrentMaxFromSelection() {
        if (currentMax && currentMax > 0) return;
        let selectedBtn = null;
        Array.from(colorsContainer.children).forEach(ch => {
            if (ch.classList.contains('selected')) selectedBtn = ch;
        });
        if (selectedBtn) {
            const ds = selectedBtn.dataset.stock;
            if (typeof ds !== 'undefined' && ds !== null) {
                const parsed = parseInt(ds, 10) || 0;
                if (parsed > 0) {
                    currentMax = parsed;
                    qtyHint.textContent = `Max: ${currentMax}`;
                }
            }
        }
        if ((!currentMax || currentMax === 0) && selectedSize && selectedColor) {
            const local = getStockFromMap(selectedSize, selectedColor);
            if (local !== null) {
                currentMax = local;
                qtyHint.textContent = `Max: ${currentMax}`;
            }
        }
        updateQuantityButtons();
    }

    // eventos de los botones de cantidad
    if (qtyIncrease) qtyIncrease.addEventListener('click', function () {
        ensureCurrentMaxFromSelection();
        let qty = parseInt(qtyValue.textContent, 10) || 1;
        if (currentMax > 0 && qty < currentMax) {
            qty++;
            qtyValue.textContent = String(qty);
        }
        updateQuantityButtons();
    });
    if (qtyDecrease) qtyDecrease.addEventListener('click', function () {
        ensureCurrentMaxFromSelection();
        let qty = parseInt(qtyValue.textContent, 10) || 1;
        if (qty > 1) {
            qty--;
            qtyValue.textContent = String(qty);
        }
        updateQuantityButtons();
    });

    // Handler: enviar al carrito
    if (addToCartBtn) {
        addToCartBtn.addEventListener('click', function () {
            const qty = parseInt(qtyValue.textContent, 10) || 1;
            if (!selectedSize || !selectedColor) return;
            // Crear y enviar un formulario POST para añadir al carrito
            const form = document.createElement('form');
            form.method = 'POST';
            form.action = '/carrito/add';
            const append = (name, value) => {
                const inp = document.createElement('input');
                inp.type = 'hidden';
                inp.name = name;
                inp.value = value;
                form.appendChild(inp);
            };
            append('productId', String(parseInt(productId, 10)));
            append('tallaId', String(selectedSize));
            append('colorId', String(selectedColor));
            append('quantity', String(qty));
            // CSRF token si existe en meta
            const metaToken = document.querySelector('meta[name="_csrf"]');
            const metaHeader = document.querySelector('meta[name="_csrf_header"]');
            const metaParam = document.querySelector('meta[name="_csrf_param"]');
            if (metaToken) {
                // token value
                const token = metaToken.getAttribute('content');
                // prefer parameter name if available, otherwise try header name, otherwise default '_csrf'
                const paramName = metaParam ? metaParam.getAttribute('content') : (metaHeader ? metaHeader.getAttribute('content') : '_csrf');
                append(paramName, token);
            } else {
                // fallback: hidden input rendered in the page
                const input = document.getElementById('csrfTokenInput');
                if (input) {
                    append(input.getAttribute('name'), input.value);
                }
            }
             document.body.appendChild(form);
             form.submit();
         });
     }

    // Inicializar usando los datos inyectados
    fetchInitial();
})();
