package com.sfi.matrix.app.goods.config;

import com.sfi.matrix.app.goods.constant.GoodsConstants;
import com.sfi.matrix.app.iam.constant.IamConstants;
import com.sfi.matrix.app.iam.entity.SysMenu;
import com.sfi.matrix.app.iam.service.MenuService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 商品权限菜单播种（幂等）：读写二分，写入 sys_menu.api_pattern 供 URL 模式兜底。
 *
 * <p>可通过 {@code matrix.goods.seed-menus=false} 关闭播种。</p>
 *
 * @author lianghang
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 11)
public class GoodsMenuInitializer implements ApplicationRunner {

    private final MenuService menuService;

    @Value("${matrix.goods.seed-menus:true}")
    private boolean seedMenus;

    public GoodsMenuInitializer(MenuService menuService) {
        this.menuService = menuService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedMenus) {
            return;
        }
        seed(GoodsConstants.PERM_GOODS_READ, "商品查询", 30, "GET:/api/goods/**");
        seed(GoodsConstants.PERM_GOODS_WRITE, "商品维护", 40, "POST:/api/goods/**");
    }

    private void seed(String permission, String name, int sortNo, String apiPattern) {
        SysMenu exists = menuService.findByPermission(permission);
        if (exists == null) {
            menuService.create(name, "C", null, permission,
                    IamConstants.MENU_SCOPE_COMMON, sortNo, apiPattern);
        } else {
            menuService.ensureApiPattern(permission, apiPattern);
        }
    }
}
