package com.sfi.matrix.app.support.entity;

import com.sfi.matrix.boot.data.jpa.entity.BaseEntity;
import com.sfi.matrix.boot.data.jpa.logicdelete.JpaDeletedFilterAspect;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.annotations.Filter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * 定时任务配置（平台级）：表配置覆盖代码 {@code @Job} 注解默认值。
 *
 * <p>一条记录对应一个已注册任务（job_key 唯一）。cron/enabled/params 由管理端维护，
 * 保存后经 {@code JobRegistrar.apply()} 立即生效不重启；表无记录时任务自动用代码默认，
 * 因此本表不是任务注册源，只是"覆盖层"——任务清单始终以代码注册表为准。</p>
 *
 * <p>平台级任务不加租户 {@code @Filter}：调度是实例级全局语义，不按租户隔离。</p>
 *
 * @author lianghang
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "sys_job")
@Filter(name = JpaDeletedFilterAspect.FILTER_NAME, condition = "deleted = false")
public class SysJob extends BaseEntity {

    /** 任务标识：@Job name 的非字母数字替换为 '-' 后小写 */
    @Column(name = "job_key")
    private String jobKey;

    @Column(name = "job_name")
    private String jobName;

    /** 实现类全限定名（只读展示） */
    @Column(name = "class_name")
    private String className;

    /** cron 表达式，覆盖代码默认 */
    @Column(name = "cron")
    private String cron;

    /** 参数 JSON 对象，运行时注入 JobContext */
    @Column(name = "params")
    private String params;

    @Column(name = "enabled")
    private Boolean enabled = Boolean.TRUE;

    @Column(name = "description")
    private String description;

    @Column(name = "deleted")
    private Boolean deleted = Boolean.FALSE;
}
