create table if not exists users
(
    id       int auto_increment primary key,
    email    varchar(255)  null unique,
    username varchar(255)  not null unique,
    password varchar(255)  not null
);

create table if not exists locations
(
    id        int auto_increment primary key,
    address   varchar(255)      not null,
    locality  varchar(255)      not null,
    country   varchar(100)      not null,
    latitude  decimal(9,6)      not null,
    longitude decimal(9,6)      not null,
    favourite boolean          not null default false
);

create table if not exists location_sets
(
    id         int auto_increment primary key,
    user_id    int           not null,
    name       varchar(255)  not null,
    travel_mode varchar(255)  not null,
    location_ids json       not null,
    foreign key (user_id) references users (id) on delete cascade,
    unique key  idx_user_locatioset_name (user_id, name)
);

create table if not exists paths
(
    id          int auto_increment primary key,
    user_id     int           not null,
    name        varchar(255)  not null,
    location_set_id int       null,
    travel_mode varchar(255)  not null,
    is_favorite boolean       not null default false,
    order_path_seg_ids json   not null,
    total_distance_meters  int  not null,
    total_duration_seconds int  not null,
    foreign key (user_id) references users (id) on delete cascade,
    foreign key (location_set_id) references location_sets (id) on delete cascade,
    unique key  idx_user_path_name (user_id, name)
);

-- Index to quickly find favorite paths for a user
create index ids_paths_on_user_id on paths (user_id, is_favorite);

create table if not exists paths_segments
(
    id          int auto_increment primary key,
    start_location_id int     not null,
    end_location_id int       not null,
    travel_mode varchar(255)  not null,
    distance_meters int       not null,
    duration_seconds int      not null,
    unique key  idx_start_end_mode (start_location_id, end_location_id, travel_mode),
    foreign key (start_location_id) references locations (id),
    foreign key (end_location_id) references locations (id)
);